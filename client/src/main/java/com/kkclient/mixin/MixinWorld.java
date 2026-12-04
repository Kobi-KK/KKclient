package com.kkclient.mixin;

import com.kkclient.module.ModuleManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time Changer: reports noon instead of the server time. */
@Mixin(World.class)
public class MixinWorld {

    @Inject(method = "getWorldTime", at = @At("HEAD"), cancellable = true)
    private void kkclient$timeChanger(CallbackInfoReturnable<Long> cir) {
        // Client world only: locking this on the integrated server would also
        // freeze mob spawning and other server-side time logic.
        if (((World) (Object) this).isRemote
                && ModuleManager.isEnabled("timechanger")) {
            cir.setReturnValue(6000L);
        }
    }
}
