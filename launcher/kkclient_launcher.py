# KKclient Launcher - Minecraft 1.8.9 launcher (offline username)
# Install deps: pip install customtkinter requests
#
# Single-file launcher. Run: python kkclient_launcher.py

import os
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

FORGE_VERSION = "1.8.9-11.15.1.2318"

def install_forge(game_dir, log, java):
    # check if already installed
    versions_dir = os.path.join(game_dir, "versions")
    forge_dir_name = None
    if os.path.isdir(versions_dir):
        for d in os.listdir(versions_dir):
            if d.startswith("1.8.9") and "forge" in d.lower():
                forge_dir_name = d
                break
    if forge_dir_name:
        log(f"Forge already installed: {forge_dir_name}")
        return forge_dir_name
    log("Downloading Forge installer...")
    url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{FORGE_VERSION}/forge-{FORGE_VERSION}-installer.jar"
    inst = os.path.join(game_dir, "forge-installer.jar")
    download_file(url, inst)
    log("Running Forge installer (client)...")
    subprocess.run([java, "-jar", inst, "--installClient", game_dir], cwd=game_dir, check=True)
    # find installed version
    for d in os.listdir(versions_dir):
        if d.startswith("1.8.9") and "forge" in d.lower():
            forge_dir_name = d
            break
    log(f"Forge installed: {forge_dir_name}")
    try:
        os.remove(inst)
    except Exception:
        pass
    return forge_dir_name

def install_client_mod(game_dir, log):
    try:
        api = f"https://api.github.com/repos/{GITHUB_REPO}/releases/latest"
        r = requests.get(api, timeout=30)
        r.raise_for_status()
        data = r.json()
        asset = None
        for a in data.get("assets", []):
            if a.get("name", "").endswith(".jar"):
                asset = a
                break
        if not asset:
            log("No client jar found in latest release; skipping mod install")
            return
        mods_dir = os.path.join(game_dir, "mods")
        os.makedirs(mods_dir, exist_ok=True)
        dest = os.path.join(mods_dir, asset["name"])
        log(f"Downloading client mod {asset['name']}...")
        download_file(asset["browser_download_url"], dest)
        log("Client mod installed to mods/")
    except Exception as e:
        log(f"Client mod download skipped: {e}")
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

class App(ctk.CTk):
    def __init__(self):
        super().__init__()
        ctk.set_appearance_mode("dark")
        self.title("KKclient")
        self.geometry("860x520")
        self.resizable(False, False)
        # center
        self.update_idletasks()
        sw = self.winfo_screenwidth(); sh = self.winfo_screenheight()
        x = (sw - 860)//2; y = (sh - 520)//2
        self.geometry(f"860x520+{x}+{y}")

        self.BG = "#000000"; self.PANEL = "#1a1a1a"; self.ACCENT = "#ffffff"
        self.TEXT = "#ffffff"; self.MUTED = "#aaaaaa"
        self.FONT = "Minecraft" if "Minecraft" in [f for f in __import__("tkinter").font.families()] else "Minecraft"
        self.TEXT = "#ffffff"; self.MUTED = "#aaaaaa"
        self.configure(fg_color=self.BG)

        self.game_dir = game_dir_default()
        os.makedirs(self.game_dir, exist_ok=True)
        self.cfg = load_config(self.game_dir)

        self.running = False
        self.process = None

        self._build_ui()
        self._load_settings_ui()

    def _build_ui(self):
        # sidebar
        self.sidebar = ctk.CTkFrame(self, width=220, fg_color=self.PANEL, corner_radius=0, border_width=0)
        self.sidebar.pack(side="left", fill="y")
        self.sidebar.pack_propagate(False)

        logo = ctk.CTkLabel(self.sidebar, text="KKclient", font=("Minecraft", 26, "bold"), text_color=self.ACCENT)
        logo.pack(pady=(40, 30))

        for name in ["Play", "Settings", "Console"]:
            b = ctk.CTkButton(self.sidebar, text=name, fg_color="transparent", hover_color="#2a2a2a",
                               text_color=self.TEXT, font=("Minecraft", 15), height=44,
                               corner_radius=12, border_width=1, border_color="#333333",
                               command=lambda n=name: self.show_page(n))
            b.pack(fill="x", padx=20, pady=6)

        # content
        self.content = ctk.CTkFrame(self, fg_color=self.BG, corner_radius=0)
        self.content.pack(side="left", fill="both", expand=True)

        self.pages = {}
        self.pages["Play"] = self._play_page()
        self.pages["Settings"] = self._settings_page()
        self.pages["Console"] = self._console_page()
        for p in self.pages.values():
            p.place(relx=0, rely=0, relwidth=1, relheight=1)
        self.show_page("Play")

    def show_page(self, name):
        for p in self.pages.values():
            p.lower()
        self.pages[name].lift()

    def _play_page(self):
        f = ctk.CTkFrame(self.content, fg_color=self.BG)
        ctk.CTkLabel(f, text="Minecraft 1.8.9", font=("Minecraft", 28, "bold"), text_color=self.TEXT).pack(pady=(60, 10))
        self.username_entry = ctk.CTkEntry(f, placeholder_text="Username", width=320, height=40,
                                          fg_color=self.PANEL, border_color=self.ACCENT, text_color=self.TEXT)
        self.username_entry.pack(pady=10)
        self.play_btn = ctk.CTkButton(f, text="PLAY", width=320, height=56, fg_color=self.ACCENT,
                                      hover_color="#5a4bd1", font=("Minecraft", 18, "bold"),
                                      corner_radius=12, command=self.on_play)
        self.play_btn.pack(pady=20)
        self.progress = ctk.CTkProgressBar(f, width=400, progress_color=self.ACCENT)
        self.progress.pack(pady=10)
        self.progress.set(0)
        self.status_label = ctk.CTkLabel(f, text="Ready", font=("Minecraft", 12), text_color=self.MUTED)
        self.status_label.pack()
        return f

    def _settings_page(self):
        f = ctk.CTkFrame(self.content, fg_color=self.BG)
        ctk.CTkLabel(f, text="Settings", font=("Minecraft", 22, "bold"), text_color=self.TEXT).pack(pady=(30, 20), anchor="w", padx=30)

        # RAM
        ctk.CTkLabel(f, text="RAM (GB)", text_color=self.MUTED, font=("Minecraft", 12)).pack(anchor="w", padx=30)
        self.ram_slider = ctk.CTkSlider(f, from_=1, to=8, number_of_steps=7, width=400)
        self.ram_slider.pack(anchor="w", padx=30, pady=(0, 16))

        # Java
        ctk.CTkLabel(f, text="Java path", text_color=self.MUTED, font=("Minecraft", 12)).pack(anchor="w", padx=30)
        row = ctk.CTkFrame(f, fg_color="transparent")
        row.pack(fill="x", padx=30, pady=(0, 16))
        self.java_entry = ctk.CTkEntry(row, width=320, fg_color=self.PANEL, text_color=self.TEXT)
        self.java_entry.pack(side="left")
        ctk.CTkButton(row, text="Browse", width=80, fg_color=self.ACCENT, command=self.browse_java).pack(side="left", padx=8)

        # game dir
        ctk.CTkLabel(f, text="Game directory", text_color=self.MUTED, font=("Minecraft", 12)).pack(anchor="w", padx=30)
        self.gamedir_entry = ctk.CTkEntry(f, width=400, fg_color=self.PANEL, text_color=self.TEXT)
        self.gamedir_entry.pack(anchor="w", padx=30, pady=(0, 16))

        # close on start
        self.close_toggle = ctk.CTkSwitch(f, text="Close launcher when game starts", progress_color=self.ACCENT)
        self.close_toggle.pack(anchor="w", padx=30, pady=10)

        ctk.CTkButton(f, text="Save", fg_color=self.ACCENT, width=120, command=self.save_settings).pack(anchor="w", padx=30, pady=20)
        return f

    def _console_page(self):
        f = ctk.CTkFrame(self.content, fg_color=self.BG)
        ctk.CTkLabel(f, text="Console", font=("Minecraft", 22, "bold"), text_color=self.TEXT).pack(pady=(20, 10), anchor="w", padx=20)
        self.console = ctk.CTkTextbox(f, fg_color=self.PANEL, text_color=self.TEXT, font=("Consolas", 11))
        self.console.pack(fill="both", expand=True, padx=20, pady=(0, 20))
        self.console.configure(state="disabled")
        return f

    def _load_settings_ui(self):
        self.username_entry.insert(0, self.cfg.get("username", "Player"))
        self.ram_slider.set(self.cfg.get("ram_gb", 2))
        jp = self.cfg.get("java_path", "")
        if not jp:
            jp, warn = detect_java()
            if warn and "Java 8 is required" not in warn:
                self.log(warn)
            if jp is None and warn:
                # could be error string
                if "Java 8 is required" in (warn or ""):
                    self.log(warn)
        self.java_entry.insert(0, jp or "")
        self.gamedir_entry.insert(0, self.game_dir)
        if self.cfg.get("close_on_start"):
            self.close_toggle.select()

    def browse_java(self):
        p = filedialog.askopenfilename(title="Select java executable", filetypes=[("Executable", "*.exe"), ("All", "*.*")])
        if p:
            self.java_entry.delete(0, "end")
            self.java_entry.insert(0, p)

    def save_settings(self):
        self.game_dir = self.gamedir_entry.get().strip() or self.game_dir
        os.makedirs(self.game_dir, exist_ok=True)
        self.cfg = {
            "username": self.username_entry.get().strip() or "Player",
            "ram_gb": int(self.ram_slider.get()),
            "java_path": self.java_entry.get().strip(),
            "close_on_start": bool(self.close_toggle.get()),
        }
        save_config(self.game_dir, self.cfg)
        self.log("Settings saved")
        self.status("Settings saved")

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

    def on_play(self):
        if self.running:
            return
        self.save_settings()
        self.running = True
        self.play_btn.configure(state="disabled")
        threading.Thread(target=self._install_and_launch, daemon=True).start()

    def _install_and_launch(self):
        try:
            # java check
            java = self.cfg["java_path"] or None
            if not java:
                jp, warn = detect_java()
                java = jp
                if warn:
                    self.log(warn)
            if not java or not os.path.exists(java):
                messagebox.showerror("Java required", "Java 8 is required for Minecraft 1.8.9. Download from https://adoptium.net/temurin/releases/?version=8")
                self._finish()
                return
            self.cfg["java_path"] = java

            self.status("Fetching manifest...")
            vjson, entry = install_version_json(self.game_dir, self.log)

            self.status("Downloading client jar...")
            install_client_jar(self.game_dir, vjson, self.log)

            self.status("Installing libraries...")
            def lib_progress(d, t, label):
                self.status(f"{label} {d}/{t}...")
                self.set_progress(d / max(t, 1))
            install_libraries(self.game_dir, vjson, self.log, lib_progress)

            self.status("Installing assets...")
            def asset_progress(d, t, label):
                self.status(f"{label} {d}/{t}...")
                self.set_progress(d / max(t, 1))
            install_assets(self.game_dir, vjson, self.log, asset_progress)

            self.status("Updating KKclient mod...")
            install_client_mod(self.game_dir, self.log)

            self.status("Installing Forge...")
            forge_name = install_forge(self.game_dir, self.log, java)
            if forge_name:
                vjson_path = os.path.join(self.game_dir, "versions", forge_name, forge_name + ".json")
                if os.path.exists(vjson_path):
                    with open(vjson_path, "r", encoding="utf-8") as f:
                        vjson = json.load(f)
                    self.log("Using Forge version JSON")

            self.status("Launching...")
            cmd = build_command(self.game_dir, vjson, self.cfg)
            self.log("Command: " + " ".join(cmd))
            self.process = subprocess.Popen(cmd, cwd=self.game_dir, stdout=subprocess.PIPE,
                                           stderr=subprocess.STDOUT, text=True, bufsize=1)
            if self.cfg.get("close_on_start"):
                self.after(0, self.destroy)
            # stream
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
        self.after(0, lambda: self.play_btn.configure(state="normal"))
        self.status("Ready")
        self.set_progress(0)

if __name__ == "__main__":
    app = App()
    app.mainloop()
