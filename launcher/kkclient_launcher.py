# KKclient Launcher - Minecraft 1.8.9 launcher (offline username)
# Install deps: pip install customtkinter requests
#
# Single-file launcher. Run: python kkclient_launcher.py

import os
import re
import sys
import json
import uuid
import hashlib
import threading
import subprocess
import shutil
import zipfile
import platform
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed

import requests
import customtkinter as ctk
from tkinter import filedialog, messagebox

# ----------------------------- Paths / config -----------------------------

def game_dir_default():
    return os.path.join(os.environ.get("APPDATA", os.path.expanduser("~")), ".kkclient")

def config_path(game_dir):
    return os.path.join(game_dir, "config.json")

DEFAULT_CONFIG = {
    "username": "Player",
    "ram_gb": 2,
    "java_path": "",
    "close_on_start": False,
    "channel": "nightly",
    "launch_vanilla": False,
}

def load_config(game_dir):
    p = config_path(game_dir)
    if os.path.exists(p):
        try:
            with open(p, "r", encoding="utf-8") as f:
                data = json.load(f)
            cfg = dict(DEFAULT_CONFIG)
            cfg.update(data)
            return cfg
        except Exception:
            return dict(DEFAULT_CONFIG)
    return dict(DEFAULT_CONFIG)

def save_config(game_dir, cfg):
    os.makedirs(game_dir, exist_ok=True)
    with open(config_path(game_dir), "w", encoding="utf-8") as f:
        json.dump(cfg, f, indent=2)

# ----------------------------- Java detection -----------------------------

def detect_java():
    # Returns (path, warning_str or None, error_str or None)
    env = os.environ.get("JAVA_HOME")
    candidates = []
    if env:
        candidates.append(os.path.join(env, "bin", "java.exe" if platform.system() == "Windows" else "java"))
    # PATH
    which = shutil.which("java")
    if which:
        candidates.append(which)
    # common folders (Windows)
    if platform.system() == "Windows":
        for base in [r"C:\Program Files\Java", r"C:\Program Files (x86)\Java",
                     r"C:\Program Files\Eclipse Adoptium", r"C:\Program Files\Adoptium"]:
            if os.path.isdir(base):
                for root, dirs, files in os.walk(base):
                    for f in files:
                        if f.lower() == "java.exe":
                            candidates.append(os.path.join(root, f))
    for c in candidates:
        if c and os.path.exists(c):
            return c, check_java_version(c)
    return None, "Java 8 is required for Minecraft 1.8.9. Download from https://adoptium.net/temurin/releases/?version=8"

def check_java_version(java_path):
    try:
        out = subprocess.run([java_path, "-version"], capture_output=True, text=True, timeout=10)
        txt = (out.stderr or out.stdout or "").lower()
        # java -version prints "1.8.x" for Java 8
        if "1.8" in txt:
            return None
        return "Detected Java is newer than 8; Minecraft 1.8.9 may not work correctly. Consider Java 8."
    except Exception:
        return None

# ----------------------------- Java discovery / download -----------------------------

def java_version_string(java_path):
    try:
        out = subprocess.run([java_path, "-version"], capture_output=True,
                             text=True, timeout=15)
        txt = (out.stderr or "") + "\n" + (out.stdout or "")
        m = re.search(r'version "([^"]+)"', txt)
        if m:
            return m.group(1)
        for line in txt.splitlines():
            if line.strip():
                return line.strip()
        return "unknown"
    except Exception:
        return "unknown"


def _java_exe():
    return "java.exe" if platform.system() == "Windows" else "java"


def list_java_installations(extra_dirs=None):
    """Return a list of {"path": ..., "version": ...} for Java installations."""
    exe = _java_exe()
    candidates = []
    seen = set()

    def add(path):
        if not path:
            return
        if not os.path.exists(path):
            return
        real = os.path.realpath(path)
        if real in seen:
            return
        seen.add(real)
        candidates.append(path)

    env = os.environ.get("JAVA_HOME")
    if env:
        add(os.path.join(env, "bin", exe))
    add(shutil.which("java"))

    bases = []
    if platform.system() == "Windows":
        bases += [
            r"C:\Program Files\Java",
            r"C:\Program Files (x86)\Java",
            r"C:\Program Files\Eclipse Adoptium",
            r"C:\Program Files\Adoptium",
            r"C:\Program Files\Microsoft",
            r"C:\Program Files\Amazon Corretto",
            r"C:\Program Files\BellSoft",
            r"C:\Program Files\Zulu",
        ]
    elif platform.system() == "Darwin":
        bases += ["/Library/Java/JavaVirtualMachines"]
    else:
        bases += ["/usr/lib/jvm", "/usr/java"]
    for d in (extra_dirs or []):
        bases.append(d)

    for base in bases:
        if not os.path.isdir(base):
            continue
        for root, dirs, files in os.walk(base):
            # limit depth to keep scanning cheap
            depth = root[len(base):].count(os.sep)
            if depth > 3:
                dirs[:] = []
                continue
            if exe in files:
                add(os.path.join(root, exe))
            if exe.lower() in [f.lower() for f in files]:
                for f in files:
                    if f.lower() == exe.lower():
                        add(os.path.join(root, f))

    result = []
    for path in candidates:
        result.append({"path": path, "version": java_version_string(path)})
    # Prefer Java 8 first, then others.
    result.sort(key=lambda r: (0 if r["version"].startswith("1.8") else 1, r["version"]))
    return result


def download_java8(game_dir, log, progress_cb=None):
    """Download a Temurin 8 JRE into <gamedir>/runtime and return java path."""
    rt = os.path.join(game_dir, "runtime")
    os.makedirs(rt, exist_ok=True)
    for root, dirs, files in os.walk(rt):
        if "java.exe" in files:
            return os.path.join(root, "java.exe")

    if progress_cb:
        progress_cb(0.05, "Resolving Java 8 download...")
    api = ("https://api.adoptium.net/v3/assets/latest/8/hotspot"
           "?architecture=x64&image_type=jre&os=windows&vendor=eclipse")
    data = fetch_json(api)
    if not isinstance(data, list) or not data:
        raise RuntimeError("No Java 8 package returned by Adoptium")
    pkg = data[0]["binary"]["package"]
    link = pkg["link"]
    name = pkg.get("name") or "temurin8-jre.zip"
    zip_path = os.path.join(rt, name)

    log(f"Downloading Java 8 ({pkg.get('size', '?')} bytes)...")
    if progress_cb:
        progress_cb(0.2, "Downloading Java 8...")
    download_file(link, zip_path)

    if progress_cb:
        progress_cb(0.7, "Extracting Java 8...")
    log("Extracting Java 8...")
    with zipfile.ZipFile(zip_path) as z:
        z.extractall(rt)
    try:
        os.remove(zip_path)
    except Exception:
        pass

    for root, dirs, files in os.walk(rt):
        if "java.exe" in files:
            p = os.path.join(root, "java.exe")
            log(f"Java 8 ready: {p}")
            if progress_cb:
                progress_cb(1.0, "Java 8 installed")
            return p
    raise RuntimeError("Java 8 extracted but java.exe was not found")

def find_runtime_java(game_dir):
    rt = os.path.join(game_dir, "runtime")
    if os.path.isdir(rt):
        for root, dirs, files in os.walk(rt):
            if "java.exe" in files:
                return os.path.join(root, "java.exe")
    return None

# ----------------------------- Download helpers -----------------------------

SESSION = requests.Session()

def fetch_json(url):
    r = SESSION.get(url, timeout=30)
    r.raise_for_status()
    return r.json()

def sha1_file(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()

def download_file(url, dest, expected_sha1=None, retries=3):
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    if os.path.exists(dest) and expected_sha1:
        try:
            if sha1_file(dest).lower() == expected_sha1.lower():
                return True
        except Exception:
            pass
    for attempt in range(retries):
        try:
            r = SESSION.get(url, timeout=60, stream=True)
            r.raise_for_status()
            tmp = dest + ".tmp"
            with open(tmp, "wb") as f:
                for chunk in r.iter_content(chunk_size=65536):
                    if chunk:
                        f.write(chunk)
            os.replace(tmp, dest)
            if expected_sha1:
                if sha1_file(dest).lower() != expected_sha1.lower():
                    raise RuntimeError("SHA1 mismatch for " + url)
            return True
        except Exception as e:
            if attempt == retries - 1:
                raise
            continue
    return False

# ----------------------------- Manifest steps -----------------------------

MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
GITHUB_REPO = "Kobi-KK/KKclient"

FORGE_VERSION = "1.8.9-11.15.1.2318-1.8.9"

def install_forge(game_dir, log, java=None):
    """Install Forge 1.8.9 without the GUI installer.

    The 1.8.9 installer only supports --extract/--installServer, so we read
    install_profile.json and lay the files out ourselves. This also means the
    install does not depend on the machine's Java version.
    """
    versions_dir = os.path.join(game_dir, "versions")
    target = "1.8.9-forge1.8.9-11.15.1.2318-1.8.9"
    vjson_path = os.path.join(versions_dir, target, target + ".json")
    if os.path.exists(vjson_path):
        log(f"Forge already installed: {target}")
        return target

    log("Downloading Forge installer...")
    url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{FORGE_VERSION}/forge-{FORGE_VERSION}-installer.jar"
    inst = os.path.join(game_dir, "forge-installer.jar")
    download_file(url, inst)

    log("Installing Forge (offline extract)...")
    lib_dir = os.path.join(game_dir, "libraries")
    os.makedirs(os.path.join(versions_dir, target), exist_ok=True)

    with zipfile.ZipFile(inst) as z:
        profile = json.loads(z.read("install_profile.json").decode("utf-8"))
        info = profile["install"]
        vinfo = profile["versionInfo"]
        vinfo["id"] = target
        with open(vjson_path, "w", encoding="utf-8") as f:
            json.dump(vinfo, f, indent=2)

        univ_rel = maven_path(info["path"])
        univ_dest = os.path.join(lib_dir, univ_rel.replace("/", os.sep))
        os.makedirs(os.path.dirname(univ_dest), exist_ok=True)
        with open(univ_dest, "wb") as f:
            f.write(z.read(info["filePath"]))
    log("Forge universal jar installed")

    # Download the libraries the Forge profile needs.
    libs = vinfo.get("libraries", [])
    total = len(libs)
    for i, lib in enumerate(libs, 1):
        if lib.get("clientreq") is False:
            continue
        name = lib["name"]
        base = (lib.get("url") or "https://libraries.minecraft.net/").rstrip("/")
        rel = maven_path(name)
        dest = os.path.join(lib_dir, rel.replace("/", os.sep))
        if os.path.exists(dest):
            continue
        sha = None
        checksums = lib.get("checksums")
        if checksums:
            sha = checksums[0]
        try:
            download_file(base + "/" + rel, dest, sha)
        except Exception as e:
            log(f"Library skipped: {name} ({e})")

    try:
        os.remove(inst)
    except Exception:
        pass
    log(f"Forge installed: {target}")
    return target

MANIFEST_ASSET_URL = f"https://github.com/{GITHUB_REPO}/releases/download/nightly/manifest.json"

def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()

def get_client_manifest(channel, log):
    r = SESSION.get(MANIFEST_ASSET_URL, timeout=30,
                    headers={"Cache-Control": "no-cache"})
    r.raise_for_status()
    data = r.json()
    channels = data.get("channels", {})
    entry = channels.get(channel) or channels.get("nightly") or channels.get("stable")
    if not entry:
        raise RuntimeError("No usable channel in manifest")
    return entry

def client_dir(game_dir):
    return os.path.join(game_dir, "kkclient")

def installed_client_version(game_dir):
    p = os.path.join(client_dir(game_dir), "version.txt")
    try:
        with open(p, "r", encoding="utf-8") as f:
            return f.read().strip() or None
    except Exception:
        return None

def installed_client_jar(game_dir):
    d = client_dir(game_dir)
    if not os.path.isdir(d):
        return None
    jars = [os.path.join(d, f) for f in os.listdir(d)
            if f.startswith("kkclient-") and f.endswith(".jar")]
    if not jars:
        return None
    return max(jars, key=os.path.getmtime)

def install_client_mod(game_dir, channel, log, progress_cb=None):
    """Fetch the manifest, update the client jar, deploy it to mods/.

    Returns the path of the client jar now in mods/, or None on failure
    when nothing is installed.
    """
    kdir = client_dir(game_dir)
    mods_dir = os.path.join(game_dir, "mods")
    os.makedirs(kdir, exist_ok=True)
    os.makedirs(mods_dir, exist_ok=True)

    if progress_cb:
        progress_cb(0.0, "Checking KKclient...")

    installed_ver = installed_client_version(game_dir)
    jar_path = installed_client_jar(game_dir)
    use_existing = False

    try:
        entry = get_client_manifest(channel, log)
        version = entry.get("version", "?")
        url = entry["url"]
        sha = entry.get("sha256")
        log(f"KKclient {version} ({channel}) available")

        if installed_ver == version and jar_path and os.path.exists(jar_path):
            log(f"KKclient {version} already installed")
        else:
            if progress_cb:
                progress_cb(0.2, f"Downloading KKclient {version}...")
            dest = os.path.join(kdir, f"kkclient-{version}.jar")
            download_file(url, dest)
            if sha and sha256_file(dest).lower() != sha.lower():
                try:
                    os.remove(dest)
                except Exception:
                    pass
                raise RuntimeError("SHA256 mismatch for client jar")
            # remove previous versions (keep disk use small)
            for f in os.listdir(kdir):
                p = os.path.join(kdir, f)
                if f.endswith(".jar") and p != dest:
                    try:
                        os.remove(p)
                    except Exception:
                        pass
            with open(os.path.join(kdir, "version.txt"), "w", encoding="utf-8") as f:
                f.write(version)
            installed_ver = version
            jar_path = dest
            log(f"Downloaded KKclient {version}")
        log(f"Installed client: {installed_ver}")
    except Exception as e:
        log(f"Client update check failed: {e}")
        if not jar_path or not os.path.exists(jar_path):
            raise RuntimeError(
                "Could not reach the KKclient manifest and no client is installed. "
                "Check your connection and try again."
            )
        log(f"Offline fallback: using installed {os.path.basename(jar_path)}")
        use_existing = True

    if not jar_path or not os.path.exists(jar_path):
        raise RuntimeError("KKclient jar is missing")

    # Deploy into mods/ under a stable name so old versions never pile up.
    target = os.path.join(mods_dir, "kkclient.jar")
    try:
        if not os.path.exists(target) or sha256_file(target) != sha256_file(jar_path):
            shutil.copyfile(jar_path, target)
        for f in os.listdir(mods_dir):
            if f != "kkclient.jar" and f.startswith("kkclient") and f.endswith(".jar"):
                try:
                    os.remove(os.path.join(mods_dir, f))
                except Exception:
                    pass
    except Exception as e:
        log(f"Could not deploy client to mods/: {e}")

    if progress_cb:
        progress_cb(1.0, "KKclient ready")
    return target


def merge_version_json(parent, child):
    merged = dict(parent)
    for k, v in child.items():
        if k == "libraries":
            continue
        merged[k] = v
    merged["libraries"] = list(parent.get("libraries", [])) + list(child.get("libraries", []))
    return merged


def resolve_version_json(game_dir, vjson, log):
    """Resolve inheritsFrom chains so Forge's JSON also includes vanilla libs."""
    seen = set()
    while vjson.get("inheritsFrom"):
        pid = vjson["inheritsFrom"]
        if pid in seen:
            break
        seen.add(pid)
        p = os.path.join(game_dir, "versions", pid, pid + ".json")
        if not os.path.exists(p):
            log(f"Parent version {pid} not found; using partial JSON")
            break
        with open(p, "r", encoding="utf-8") as f:
            parent = json.load(f)
        vjson = merge_version_json(parent, vjson)
    return vjson
ASSET_BASE = "https://resources.download.minecraft.net"

def find_version_entry():
    data = fetch_json(MANIFEST_URL)
    for v in data.get("versions", []):
        if v.get("id") == "1.8.9":
            return v
    raise RuntimeError("Minecraft 1.8.9 not found in manifest")

def install_version_json(game_dir, log):
    entry = find_version_entry()
    vdir = os.path.join(game_dir, "versions", "1.8.9")
    os.makedirs(vdir, exist_ok=True)
    jpath = os.path.join(vdir, "1.8.9.json")
    download_file(entry["url"], jpath)
    with open(jpath, "r", encoding="utf-8") as f:
        vjson = json.load(f)
    log("Downloaded version JSON")
    return vjson, entry

def install_client_jar(game_dir, vjson, log):
    url = vjson["downloads"]["client"]["url"]
    sha1 = vjson["downloads"]["client"].get("sha1")
    jpath = os.path.join(game_dir, "versions", "1.8.9", "1.8.9.jar")
    download_file(url, jpath, sha1)
    log("Client jar ready")

OS_NAME = {"Windows": "windows", "Darwin": "osx", "Linux": "linux"}.get(platform.system(), "linux")

def rule_applies(rule):
    # returns True if this rule allows (action allow) given os
    osr = rule.get("os", {})
    name = osr.get("name")
    if name and name != OS_NAME:
        return False
    arch = osr.get("arch")
    if arch:
        # simple: only 64-bit assumed
        if arch != "x86" and OS_NAME != "windows":
            pass
    return True

def library_allowed(lib):
    rules = lib.get("rules")
    if not rules:
        return True
    # Minecraft rules: allow if any allow rule matches and no deny rule matches
    allowed = False
    for r in rules:
        if not rule_applies(r):
            continue
        if r.get("action") == "allow":
            allowed = True
        elif r.get("action") == "deny":
            allowed = False
    return allowed

def natives_classifier(lib):
    nat = lib.get("natives")
    if not nat:
        return None
    tmpl = nat.get(OS_NAME)
    if not tmpl:
        return None
    arch = "64" if platform.architecture()[0] == "64bit" else "32"
    return tmpl.replace("${arch}", arch)

def install_libraries(game_dir, vjson, log, progress_cb):
    libs = vjson.get("libraries", [])
    total = len(libs)
    done = 0
    lib_dir = os.path.join(game_dir, "libraries")
    natives_dir = os.path.join(game_dir, "versions", "1.8.9", "natives")
    os.makedirs(natives_dir, exist_ok=True)
    cp_entries = []
    for lib in libs:
        done += 1
        if not library_allowed(lib):
            progress_cb(done, total, "Installing libraries")
            continue
        # artifact
        art = lib.get("downloads", {}).get("artifact")
        if art:
            path = art["path"] if "path" in art else None
            # build path from maven coords if missing
            if not path:
                path = maven_path(lib["name"])
            dest = os.path.join(lib_dir, path.replace("/", os.sep))
            download_file(art["url"], dest, art.get("sha1"))
        # natives
        cls = natives_classifier(lib)
        if cls:
            nart = lib.get("downloads", {}).get("classifiers", {}).get(cls)
            if nart:
                path = nart["path"] if "path" in nart else maven_path(lib["name"], cls)
                dest = os.path.join(lib_dir, path.replace("/", os.sep))
                download_file(nart["url"], dest, nart.get("sha1"))
                # extract
                extract_natives(dest, natives_dir, lib.get("extract", {}))
        progress_cb(done, total, "Installing libraries")
    log("Libraries installed")

def maven_path(name, classifier=None):
    # group:artifact:version[:classifier]
    parts = name.split(":")
    group = parts[0].replace(".", "/")
    artifact = parts[1]
    version = parts[2]
    if classifier is None and len(parts) > 3:
        classifier = parts[3]
    fname = f"{artifact}-{version}"
    if classifier:
        fname += f"-{classifier}"
    fname += ".jar"
    return f"{group}/{artifact}/{version}/{fname}"

def extract_natives(jar_path, dest, extract_cfg):
    exclude = (extract_cfg or {}).get("exclude", [])
    try:
        with zipfile.ZipFile(jar_path) as z:
            for info in z.infolist():
                if info.is_dir():
                    continue
                n = info.filename
                if any(n.startswith(e.replace("*", "")) for e in exclude if not e.startswith("*")):
                    # handle META-INF
                    if "META-INF" in n:
                        continue
                if n.startswith("META-INF"):
                    continue
                skip = False
                for e in exclude:
                    e2 = e.replace("*", "")
                    if e2 and n.startswith(e2.rstrip("/")):
                        skip = True
                        break
                if skip:
                    continue
                target = os.path.join(dest, n)
                os.makedirs(os.path.dirname(target), exist_ok=True)
                with z.open(info) as src, open(target, "wb") as out:
                    out.write(src.read())
    except Exception:
        pass

def install_assets(game_dir, vjson, log, progress_cb):
    aindex = vjson["assetIndex"]
    aid = aindex["id"]
    idx_dir = os.path.join(game_dir, "assets", "indexes")
    os.makedirs(idx_dir, exist_ok=True)
    idx_path = os.path.join(idx_dir, f"{aid}.json")
    download_file(aindex["url"], idx_path, aindex.get("sha1"))
    with open(idx_path, "r", encoding="utf-8") as f:
        index = json.load(f)
    objs = index.get("objects", {})
    total = len(objs)
    done = [0]
    lock = threading.Lock()
    def dl_one(item):
        name, info = item
        h = info["hash"]
        prefix = h[:2]
        dest = os.path.join(game_dir, "assets", "objects", prefix, h)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        if os.path.exists(dest):
            try:
                if sha1_file(dest).lower() == h.lower():
                    return
            except Exception:
                pass
        url = f"{ASSET_BASE}/{prefix}/{h}"
        download_file(url, dest, h)
    with ThreadPoolExecutor(max_workers=16) as ex:
        futs = [ex.submit(dl_one, it) for it in objs.items()]
        for fut in as_completed(futs):
            done[0] += 1
            progress_cb(done[0], total, "Downloading assets")
    log("Assets installed")

# ----------------------------- Build command -----------------------------

def offline_uuid(name):
    return str(uuid.uuid3(uuid.NAMESPACE_DNS, "OfflinePlayer:" + name))

def build_classpath(game_dir, vjson):
    cp = []
    lib_dir = os.path.join(game_dir, "libraries")
    for lib in vjson.get("libraries", []):
        if not library_allowed(lib):
            continue
        art = lib.get("downloads", {}).get("artifact")
        if art and "path" in art:
            cp.append(os.path.join(lib_dir, art["path"].replace("/", os.sep)))
        else:
            # fallback
            cp.append(os.path.join(lib_dir, maven_path(lib["name"]).replace("/", os.sep)))
        # natives jars not on classpath (extracted)
    client_jar = os.path.join(game_dir, "versions", "1.8.9", "1.8.9.jar")
    cp.append(client_jar)
    sep = ";" if platform.system() == "Windows" else ":"
    return sep.join(cp)

def build_command(game_dir, vjson, cfg):
    java = cfg["java_path"] or detect_java()[0]
    if not java:
        raise RuntimeError("Java not found")
    ram = cfg["ram_gb"]
    natives_dir = os.path.join(game_dir, "versions", "1.8.9", "natives")
    cp = build_classpath(game_dir, vjson)
    main_class = vjson.get("mainClass", "net.minecraft.client.main.Main")
    args_str = vjson.get("minecraftArguments", "")
    username = cfg["username"]
    replacements = {
        "${auth_player_name}": username,
        "${version_name}": "1.8.9",
        "${game_directory}": game_dir,
        "${assets_root}": os.path.join(game_dir, "assets"),
        "${assets_index_name}": vjson["assetIndex"]["id"],
        "${auth_uuid}": offline_uuid(username),
        "${auth_access_token}": "0",
        "${user_type}": "legacy",
        "${version_type}": "release",
        "${user_properties}": "{}",
    }
    for k, v in replacements.items():
        args_str = args_str.replace(k, v)
    cmd = [java, f"-Xmx{ram}G", "-Xms512M",
           f"-Djava.library.path={natives_dir}",
           "-cp", cp, main_class] + args_str.split()
    return cmd

# ----------------------------- UI -----------------------------

FONT = "Segoe UI"

class App(ctk.CTk):
    BG = "#050505"
    SURFACE = "#0f0f0f"
    SURFACE_2 = "#161616"
    BORDER = "#242424"
    TEXT = "#ffffff"
    MUTED = "#9a9a9a"
    ACCENT = "#ffffff"
    ACCENT_HOVER = "#d9d9d9"

    def __init__(self):
        super().__init__()
        ctk.set_appearance_mode("dark")
        self.title("KKclient")
        self.geometry("980x620")
        self.minsize(860, 560)
        self.configure(fg_color=self.BG)

        self.update_idletasks()
        sw = self.winfo_screenwidth(); sh = self.winfo_screenheight()
        w, h = 980, 620
        self.geometry(f"{w}x{h}+{max((sw - w) // 2, 0)}+{max((sh - h) // 2, 0)}")

        self.game_dir = game_dir_default()
        os.makedirs(self.game_dir, exist_ok=True)
        self.cfg = load_config(self.game_dir)

        self.running = False
        self.process = None
        self._java_map = {}
        self._client_version = None

        self._build_ui()
        self._load_settings_ui()
        self._refresh_cards()
        self._load_news_async()

    # ------------------------------------------------------------------ layout
    def _build_ui(self):
        self.grid_columnconfigure(0, weight=1)
        self.grid_rowconfigure(1, weight=1)

        self._build_topbar()

        self.content = ctk.CTkFrame(self, fg_color=self.BG, corner_radius=0)
        self.content.grid(row=1, column=0, sticky="nsew")
        self.content.grid_rowconfigure(0, weight=1)
        self.content.grid_columnconfigure(0, weight=1)

        self.pages = {}
        self.pages["Play"] = self._home_page()
        self.pages["Mods"] = self._mods_page()
        self.pages["Settings"] = self._settings_page()
        self.pages["Console"] = self._console_page()
        for p in self.pages.values():
            p.grid(row=0, column=0, sticky="nsew")
        self.show_page("Play")

    def _build_topbar(self):
        top = ctk.CTkFrame(self, height=56, fg_color=self.SURFACE, corner_radius=0)
        top.grid(row=0, column=0, sticky="ew")
        top.grid_propagate(False)

        ctk.CTkLabel(top, text="KKCLIENT", font=(FONT, 15, "bold"),
                     text_color=self.TEXT).pack(side="left", padx=(24, 30))

        self.nav_buttons = {}
        for name in ["Play", "Mods", "Settings", "Console"]:
            b = ctk.CTkButton(top, text=name, width=84, height=34, fg_color="transparent",
                              hover_color=self.SURFACE_2, text_color=self.MUTED,
                              font=(FONT, 13), corner_radius=8,
                              command=lambda n=name: self.show_page(n))
            b.pack(side="left", padx=2)
            self.nav_buttons[name] = b

        self.top_user = ctk.CTkLabel(top, text="Offline", font=(FONT, 12),
                                     text_color=self.MUTED)
        self.top_user.pack(side="right", padx=24)

    def show_page(self, name):
        page = self.pages.get(name)
        if page is None:
            return
        page.tkraise()
        for n, b in self.nav_buttons.items():
            if n == name:
                b.configure(fg_color=self.SURFACE_2, text_color=self.TEXT)
            else:
                b.configure(fg_color="transparent", text_color=self.MUTED)
        if name == "Console":
            self.console.see("end")

    # ------------------------------------------------------------------ helpers
    def _chip(self, parent, text):
        chip = ctk.CTkFrame(parent, fg_color="transparent", corner_radius=8,
                             border_width=1, border_color=self.BORDER)
        label = ctk.CTkLabel(chip, text=text, font=(FONT, 11), text_color=self.MUTED)
        label.pack(padx=10, pady=4)
        return chip, label

    def _card(self, parent, pady=(0, 16)):
        card = ctk.CTkFrame(parent, fg_color=self.SURFACE, corner_radius=14,
                            border_width=1, border_color=self.BORDER)
        card.pack(fill="x", pady=pady)
        return card

    def _card_title(self, card, text):
        ctk.CTkLabel(card, text=text, font=(FONT, 11, "bold"),
                     text_color=self.MUTED).pack(anchor="w", padx=20, pady=(16, 10))

    def _info_card(self, parent, title, value, sub=""):
        card = ctk.CTkFrame(parent, fg_color=self.SURFACE, corner_radius=14,
                            border_width=1, border_color=self.BORDER)
        ctk.CTkLabel(card, text=title, font=(FONT, 10, "bold"),
                     text_color=self.MUTED).pack(anchor="w", padx=18, pady=(16, 4))
        v = ctk.CTkLabel(card, text=value, font=(FONT, 18, "bold"), text_color=self.TEXT,
                         anchor="w", justify="left", wraplength=240)
        v.pack(anchor="w", padx=18)
        s = None
        if sub:
            s = ctk.CTkLabel(card, text=sub, font=(FONT, 11), text_color=self.MUTED,
                             anchor="w", justify="left", wraplength=240)
            s.pack(anchor="w", padx=18, pady=(2, 16))
        return card, v, s

    # ------------------------------------------------------------------ pages
    def _home_page(self):
        page = ctk.CTkFrame(self.content, fg_color=self.BG)
        page.grid_rowconfigure(0, weight=1)
        page.grid_rowconfigure(1, weight=0)
        page.grid_columnconfigure(0, weight=1)

        hero = ctk.CTkFrame(page, fg_color="#0b0b0b", corner_radius=0)
        hero.grid(row=0, column=0, sticky="nsew")

        # faint watermark for depth (cheap, static)
        ctk.CTkLabel(hero, text="KK", font=(FONT, 210, "bold"),
                     text_color="#111111").place(relx=1.0, rely=1.0, x=-40, y=-30, anchor="se")

        ctk.CTkLabel(hero, text="Minecraft 1.8.9", font=(FONT, 42, "bold"),
                     text_color=self.TEXT).place(x=44, rely=0.16, anchor="w")
        ctk.CTkLabel(hero, text="KKclient", font=(FONT, 16),
                     text_color=self.MUTED).place(x=46, rely=0.31, anchor="w")

        chips = ctk.CTkFrame(hero, fg_color="transparent")
        chips.place(x=44, rely=0.41, anchor="w")
        vchip, self.version_chip = self._chip(chips, "not installed")
        vchip.pack(side="left", padx=(0, 8))
        cchip, self.channel_chip = self._chip(chips, "nightly")
        cchip.pack(side="left")

        actions = ctk.CTkFrame(hero, fg_color="transparent")
        actions.place(x=44, rely=0.56, anchor="w")
        self.username_entry = ctk.CTkEntry(actions, placeholder_text="Username", width=240,
                                           height=42, fg_color=self.SURFACE_2,
                                           border_color=self.BORDER, text_color=self.TEXT)
        self.username_entry.pack(side="left")
        self.play_btn = ctk.CTkButton(actions, text="PLAY", width=150, height=44,
                                      fg_color=self.ACCENT, hover_color=self.ACCENT_HOVER,
                                      text_color="#050505", font=(FONT, 14, "bold"),
                                      corner_radius=10, command=self.on_play)
        self.play_btn.pack(side="left", padx=12)

        prog = ctk.CTkFrame(hero, fg_color="transparent")
        prog.place(x=44, rely=0.72, anchor="w", relwidth=0.42)
        self.progress = ctk.CTkProgressBar(prog, progress_color=self.ACCENT,
                                           fg_color=self.SURFACE_2, height=5, corner_radius=3)
        self.progress.pack(fill="x")
        self.progress.set(0)
        self.status_label = ctk.CTkLabel(prog, text="Ready", font=(FONT, 11),
                                         text_color=self.MUTED)
        self.status_label.pack(anchor="w", pady=(6, 0))

        ctk.CTkLabel(hero, text="Offline mode", font=(FONT, 11),
                     text_color=self.MUTED).place(x=46, rely=0.90, anchor="w")

        # bottom cards
        cards = ctk.CTkFrame(page, fg_color=self.BG, corner_radius=0)
        cards.grid(row=1, column=0, sticky="ew", padx=24, pady=20)
        for i in range(3):
            cards.grid_columnconfigure(i, weight=1, uniform="cards")
        c1, self.version_card, _ = self._info_card(cards, "VERSION", "1.8.9", "Forge")
        c1.grid(row=0, column=0, sticky="nsew", padx=(0, 8))
        c2, self.client_card, self.client_sub = self._info_card(cards, "CLIENT", "Not installed", "nightly")
        c2.grid(row=0, column=1, sticky="nsew", padx=8)
        c3, self.news_card, _ = self._info_card(cards, "LATEST", "News", "Loading release...")
        c3.grid(row=0, column=2, sticky="nsew", padx=(8, 0))

        return page

    def _mods_page(self):
        page = ctk.CTkFrame(self.content, fg_color=self.BG)
        wrap = ctk.CTkFrame(page, fg_color="transparent")
        wrap.pack(fill="both", expand=True, padx=34, pady=26)
        card = ctk.CTkFrame(wrap, fg_color=self.SURFACE, corner_radius=14,
                            border_width=1, border_color=self.BORDER)
        card.pack(fill="x")
        ctk.CTkLabel(card, text="Mods", font=(FONT, 24, "bold"),
                     text_color=self.TEXT).pack(anchor="w", padx=24, pady=(22, 6))
        ctk.CTkLabel(card, text="Mod manager coming soon. KKclient loads from the mods folder.",
                     font=(FONT, 12), text_color=self.MUTED).pack(anchor="w", padx=26, pady=(0, 24))
        return page

    def _settings_page(self):
        page = ctk.CTkFrame(self.content, fg_color=self.BG)
        scroll = ctk.CTkScrollableFrame(page, fg_color=self.BG)
        scroll.pack(fill="both", expand=True, padx=20, pady=18)
        ctk.CTkLabel(scroll, text="Settings", font=(FONT, 22, "bold"),
                     text_color=self.TEXT).pack(anchor="w", pady=(2, 14))

        # ---- Game ----
        game = self._card(scroll)
        self._card_title(game, "GAME")

        ramrow = ctk.CTkFrame(game, fg_color="transparent")
        ramrow.pack(fill="x", padx=20, pady=(0, 6))
        ctk.CTkLabel(ramrow, text="Memory (RAM)", font=(FONT, 12),
                     text_color=self.MUTED).pack(side="left")
        self.ram_value = ctk.CTkLabel(ramrow, text="2 GB", font=(FONT, 12, "bold"),
                                      text_color=self.TEXT)
        self.ram_value.pack(side="right")
        self.ram_slider = ctk.CTkSlider(game, from_=1, to=8, number_of_steps=7,
                                        progress_color=self.TEXT, button_color=self.TEXT,
                                        button_hover_color=self.ACCENT_HOVER,
                                        command=self._on_ram_change)
        self.ram_slider.pack(fill="x", padx=20, pady=(0, 16))

        ctk.CTkLabel(game, text="Java path", font=(FONT, 12),
                     text_color=self.MUTED).pack(anchor="w", padx=20)
        jrow = ctk.CTkFrame(game, fg_color="transparent")
        jrow.pack(fill="x", padx=20, pady=(4, 10))
        self.java_entry = ctk.CTkEntry(jrow, fg_color=self.SURFACE_2,
                                       border_color=self.BORDER, text_color=self.TEXT)
        self.java_entry.pack(side="left", fill="x", expand=True)
        ctk.CTkButton(jrow, text="Browse", width=82, fg_color="#ffffff", text_color="#050505",
                      hover_color=self.ACCENT_HOVER, command=self.browse_java).pack(side="left", padx=(8, 0))

        ctk.CTkLabel(game, text="Detected Java", font=(FONT, 12),
                     text_color=self.MUTED).pack(anchor="w", padx=20)
        drow = ctk.CTkFrame(game, fg_color="transparent")
        drow.pack(fill="x", padx=20, pady=(4, 6))
        self.java_menu = ctk.CTkOptionMenu(drow, values=["(click Detect)"], width=290,
                                           fg_color=self.SURFACE_2, button_color="#ffffff",
                                           button_hover_color=self.ACCENT_HOVER,
                                           text_color=self.TEXT, command=self.on_java_selected)
        self.java_menu.pack(side="left")
        ctk.CTkButton(drow, text="Detect", width=76, fg_color="#ffffff", text_color="#050505",
                      hover_color=self.ACCENT_HOVER, command=self.detect_java_ui).pack(side="left", padx=8)
        ctk.CTkButton(drow, text="Download Java 8", width=140, fg_color="transparent",
                      hover_color=self.SURFACE_2, border_width=1, border_color=self.BORDER,
                      text_color=self.TEXT, command=self.download_java8_ui).pack(side="left")
        self.java_scan_label = ctk.CTkLabel(game, text="", font=(FONT, 11),
                                            text_color=self.MUTED)
        self.java_scan_label.pack(anchor="w", padx=20, pady=(0, 14))

        ctk.CTkLabel(game, text="Game directory", font=(FONT, 12),
                     text_color=self.MUTED).pack(anchor="w", padx=20)
        self.gamedir_entry = ctk.CTkEntry(game, fg_color=self.SURFACE_2,
                                          border_color=self.BORDER, text_color=self.TEXT)
        self.gamedir_entry.pack(fill="x", padx=20, pady=(4, 20))

        # ---- Launcher ----
        launcher = self._card(scroll)
        self._card_title(launcher, "LAUNCHER")
        self.close_toggle = ctk.CTkSwitch(launcher, text="Close launcher when game starts",
                                          progress_color="#ffffff", text_color=self.TEXT,
                                          font=(FONT, 12))
        self.close_toggle.pack(anchor="w", padx=20, pady=(0, 12))

        crow = ctk.CTkFrame(launcher, fg_color="transparent")
        crow.pack(fill="x", padx=20, pady=(0, 12))
        ctk.CTkLabel(crow, text="Client channel", font=(FONT, 12),
                     text_color=self.MUTED).pack(side="left")
        self.channel_menu = ctk.CTkOptionMenu(crow, values=["stable", "nightly"], width=140,
                                              fg_color=self.SURFACE_2, button_color="#ffffff",
                                              button_hover_color=self.ACCENT_HOVER,
                                              text_color=self.TEXT, command=self._on_channel_change)
        self.channel_menu.pack(side="right")

        self.vanilla_toggle = ctk.CTkSwitch(launcher, text="Launch vanilla 1.8.9 (debug)",
                                            progress_color="#ffffff", text_color=self.TEXT,
                                            font=(FONT, 12))
        self.vanilla_toggle.pack(anchor="w", padx=20, pady=(0, 20))

        ctk.CTkButton(scroll, text="Save settings", fg_color="#ffffff", text_color="#050505",
                      hover_color=self.ACCENT_HOVER, font=(FONT, 13, "bold"),
                      height=42, corner_radius=10, command=self.save_settings).pack(
            fill="x", pady=(0, 20))
        return page

    def _console_page(self):
        page = ctk.CTkFrame(self.content, fg_color=self.BG)
        header = ctk.CTkFrame(page, fg_color="transparent")
        header.pack(fill="x", padx=24, pady=(22, 10))
        ctk.CTkLabel(header, text="Console", font=(FONT, 22, "bold"),
                     text_color=self.TEXT).pack(side="left")
        ctk.CTkButton(header, text="Clear", width=76, fg_color="transparent",
                      hover_color=self.SURFACE_2, border_width=1, border_color=self.BORDER,
                      text_color=self.TEXT, command=self.clear_console).pack(side="right")
        ctk.CTkButton(header, text="Copy", width=76, fg_color="transparent",
                      hover_color=self.SURFACE_2, border_width=1, border_color=self.BORDER,
                      text_color=self.TEXT, command=self.copy_console).pack(side="right", padx=8)

        shell = ctk.CTkFrame(page, fg_color=self.SURFACE, corner_radius=12,
                             border_width=1, border_color=self.BORDER)
        shell.pack(fill="both", expand=True, padx=20, pady=(0, 20))
        self.console = ctk.CTkTextbox(shell, fg_color="transparent", text_color=self.TEXT,
                                      font=("Consolas", 11))
        self.console.pack(fill="both", expand=True, padx=12, pady=12)
        self.console.configure(state="disabled")
        return page

    # ------------------------------------------------------------------ live helpers
    def _on_ram_change(self, value):
        self.ram_value.configure(text=f"{int(float(value))} GB")

    def _on_channel_change(self, value):
        self.channel_chip.configure(text=value)

    def _refresh_cards(self):
        try:
            ver = installed_client_version(self.game_dir)
        except Exception:
            ver = None
        self._client_version = ver
        channel = self.cfg.get("channel", "nightly")
        if ver:
            self.version_chip.configure(text=f"KKclient {ver}")
            self.client_card.configure(text=ver)
        else:
            self.version_chip.configure(text="not installed")
            self.client_card.configure(text="Not installed")
        if getattr(self, "client_sub", None):
            self.client_sub.configure(text=channel)
        self.channel_chip.configure(text=channel)
        if getattr(self, "top_user", None):
            self.top_user.configure(text=self.cfg.get("username", "Offline"))

    # keep old name for callers
    def _refresh_chips(self):
        self._refresh_cards()

    def clear_console(self):
        self.console.configure(state="normal")
        self.console.delete("1.0", "end")
        self.console.configure(state="disabled")

    def copy_console(self):
        try:
            text = self.console.get("1.0", "end").strip()
            self.clipboard_clear()
            self.clipboard_append(text)
            self.status("Console copied")
        except Exception:
            pass

    def _load_news_async(self):
        def work():
            title = "KKclient"
            body = "No release notes available offline."
            try:
                r = SESSION.get(f"https://api.github.com/repos/{GITHUB_REPO}/releases",
                                timeout=20)
                r.raise_for_status()
                releases = r.json()
                if releases:
                    rel = releases[0]
                    title = rel.get("name") or rel.get("tag_name") or "KKclient"
                    body = (rel.get("body") or "").strip()
                else:
                    body = "No releases yet. Press PLAY to build/download the client."
            except Exception:
                body = ("Could not load the latest release notes. "
                        "You can still play if the client is installed.")

            def apply():
                if getattr(self, "news_card", None):
                    self.news_card.configure(text=title)
            self.after(0, apply)

        threading.Thread(target=work, daemon=True).start()

    # ------------------------------------------------------------------ settings
    def _load_settings_ui(self):
        self.username_entry.insert(0, self.cfg.get("username", "Player"))
        self.ram_slider.set(self.cfg.get("ram_gb", 2))
        self._on_ram_change(self.cfg.get("ram_gb", 2))

        jp = self.cfg.get("java_path", "")
        if not jp:
            jp = find_runtime_java(self.game_dir)
        if not jp:
            jp, warn = detect_java()
            if warn and "Java 8 is required" not in warn:
                self.log(warn)
            if jp is None and warn and "Java 8 is required" in (warn or ""):
                self.log(warn)
        self.java_entry.insert(0, jp or "")
        self.gamedir_entry.insert(0, self.game_dir)
        if self.cfg.get("close_on_start"):
            self.close_toggle.select()
        self.vanilla_toggle.deselect()
        self.channel_menu.set(self.cfg.get("channel", "nightly"))
        if self.cfg.get("launch_vanilla"):
            self.vanilla_toggle.select()

    def browse_java(self):
        p = filedialog.askopenfilename(title="Select java executable",
                                       filetypes=[("Executable", "*.exe"), ("All", "*.*")])
        if p:
            self.java_entry.delete(0, "end")
            self.java_entry.insert(0, p)

    def on_java_selected(self, label):
        path = self._java_map.get(label)
        if path:
            self.java_entry.delete(0, "end")
            self.java_entry.insert(0, path)

    def detect_java_ui(self):
        self.java_scan_label.configure(text="Scanning for Java installations...")

        def work():
            runtime = os.path.join(self.game_dir, "runtime")
            try:
                insts = list_java_installations(extra_dirs=[runtime])
            except Exception as e:
                insts = []
                self.log(f"Java scan failed: {e}")

            def apply():
                self._java_map = {}
                labels = []
                for inst in insts:
                    label = f"Java {inst['version']}  |  {inst['path']}"
                    if len(label) > 80:
                        label = label[:77] + "..."
                    base = label
                    n = 2
                    while label in self._java_map:
                        label = f"{base} ({n})"
                        n += 1
                    self._java_map[label] = inst["path"]
                    labels.append(label)
                if not labels:
                    labels = ["(no Java found)"]
                self.java_menu.configure(values=labels)
                self.java_menu.set(labels[0])
                if insts:
                    self.on_java_selected(labels[0])
                    self.java_scan_label.configure(
                        text=f"{len(insts)} Java installation(s) found — Java 8 is recommended")
                else:
                    self.java_scan_label.configure(text="No Java found. Use 'Download Java 8'.")
            self.after(0, apply)

        threading.Thread(target=work, daemon=True).start()

    def download_java8_ui(self):
        self.java_scan_label.configure(text="Downloading Java 8...")

        def progress(frac, label):
            self.after(0, lambda: self.java_scan_label.configure(text=label))

        def work():
            try:
                path = download_java8(self.game_dir, self.log, progress)

                def apply():
                    self.java_entry.delete(0, "end")
                    self.java_entry.insert(0, path)
                    self.java_scan_label.configure(text=f"Java 8 installed: {path}")
                self.after(0, apply)
                self.status("Java 8 installed")
            except Exception as e:
                self.log(f"Java 8 download failed: {e}")
                self.after(0, lambda: self.java_scan_label.configure(
                    text=f"Java 8 download failed: {e}"))
        threading.Thread(target=work, daemon=True).start()

    def save_settings(self):
        self.game_dir = self.gamedir_entry.get().strip() or self.game_dir
        os.makedirs(self.game_dir, exist_ok=True)
        self.cfg = {
            "username": self.username_entry.get().strip() or "Player",
            "ram_gb": int(float(self.ram_slider.get())),
            "java_path": self.java_entry.get().strip(),
            "close_on_start": bool(self.close_toggle.get()),
            "channel": self.channel_menu.get(),
            "launch_vanilla": bool(self.vanilla_toggle.get()),
        }
        save_config(self.game_dir, self.cfg)
        self._refresh_cards()
        self.log("Settings saved")
        self.status("Settings saved")

    # ------------------------------------------------------------------ status plumbing
    def log(self, msg):
        def _do():
            self.console.configure(state="normal")
            self.console.insert("end", str(msg) + "\n")
            self.console.see("end")
            self.console.configure(state="disabled")
        self.after(0, _do)

    def status(self, msg):
        self.after(0, lambda: self.status_label.configure(text=msg))

    def set_progress(self, v):
        self.after(0, lambda: self.progress.set(v))

    # ------------------------------------------------------------------ launch
    def on_play(self):
        if self.running:
            return
        self.save_settings()
        self.running = True
        self.play_btn.configure(state="disabled", text="WORKING...")
        threading.Thread(target=self._install_and_launch, daemon=True).start()

    def _install_and_launch(self):
        try:
            java = self.cfg["java_path"] or None
            if not java:
                java = find_runtime_java(self.game_dir)
            if not java:
                jp, warn = detect_java()
                java = jp
                if warn:
                    self.log(warn)
            if not java or not os.path.exists(java):
                messagebox.showerror(
                    "Java required",
                    "Java 8 is required for Minecraft 1.8.9.\n"
                    "Open Settings -> Download Java 8 to install it automatically.")
                self._finish()
                return
            self.cfg["java_path"] = java

            self.status("Fetching manifest...")
            self.set_progress(0.02)
            vjson, entry = install_version_json(self.game_dir, self.log)

            self.status("Downloading client jar...")
            self.set_progress(0.08)
            install_client_jar(self.game_dir, vjson, self.log)

            self.status("Installing libraries...")
            def lib_progress(d, t, label):
                self.status(f"{label} {d}/{t}...")
                self.set_progress(0.1 + 0.35 * (d / max(t, 1)))
            install_libraries(self.game_dir, vjson, self.log, lib_progress)

            self.status("Installing assets...")
            def asset_progress(d, t, label):
                self.status(f"{label} {d}/{t}...")
                self.set_progress(0.45 + 0.35 * (d / max(t, 1)))
            install_assets(self.game_dir, vjson, self.log, asset_progress)

            if self.cfg.get("launch_vanilla"):
                self.log("Debug: launching vanilla 1.8.9 (KKclient disabled)")
            else:
                self.status("Installing Forge...")
                self.set_progress(0.82)
                forge_name = install_forge(self.game_dir, self.log, java)
                if forge_name:
                    vjson_path = os.path.join(self.game_dir, "versions", forge_name, forge_name + ".json")
                    if os.path.exists(vjson_path):
                        with open(vjson_path, "r", encoding="utf-8") as f:
                            vjson = json.load(f)
                        vjson = resolve_version_json(self.game_dir, vjson, self.log)
                        self.log("Using Forge version JSON")

                self.status("Updating KKclient...")
                def client_progress(frac, label):
                    self.set_progress(0.85 + 0.1 * frac)
                    self.status(label)
                install_client_mod(self.game_dir, self.cfg.get("channel", "nightly"),
                                   self.log, client_progress)
                self.after(0, self._refresh_cards)

            self.status("Launching...")
            self.set_progress(1.0)
            cmd = build_command(self.game_dir, vjson, self.cfg)
            self.log("Command: " + " ".join(cmd))
            self.process = subprocess.Popen(cmd, cwd=self.game_dir, stdout=subprocess.PIPE,
                                            stderr=subprocess.STDOUT, text=True, bufsize=1)
            if self.cfg.get("close_on_start"):
                self.after(0, self.destroy)
            for line in self.process.stdout:
                self.log(line.rstrip())
            self.process.wait()
            self.log(f"Game exited with code {self.process.returncode}")
        except Exception as e:
            self.log(f"Error: {e}")
            self.status(f"Error: {e}")
        finally:
            self._finish()

    def _finish(self):
        self.running = False
        self.process = None
        self.after(0, lambda: self.play_btn.configure(state="normal", text="PLAY"))
        self.status("Ready")
        self.set_progress(0)
        self.after(0, self._refresh_cards)

if __name__ == "__main__":
    app = App()
    app.mainloop()
