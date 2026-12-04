package com.kkclient.mixin;

import com.kkclient.ClientEvents;
import com.kkclient.module.ModuleManager;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Toggle Sneak.
 *
 * Vanilla fills {@link MovementInput} from the sneak key. At the end of that
 * method we keep sneak held and apply the same 0.3 walk speed multiplier
 * vanilla uses, but only when the key was not already down (otherwise it
 * would be applied twice).
 *
 * The fields are read through the public {@link MovementInput} superclass
 * instead of {@code @Shadow}: the mixin class is not a real subclass, but the
 * runtime target always is, so the cast is safe and avoids relying on shadow
 * resolution for inherited fields.
 */
@Mixin(MovementInputFromOptions.class)
public class MixinMovementInputFromOptions {

    @Inject(method = "updatePlayerMoveState", at = @At("RETURN"))
    private void kkclient$toggleSneak(CallbackInfo ci) {
        if (!ModuleManager.isEnabled("togglesneak")
                || !ClientEvents.toggleSneakActive()) {
            return;
        }
        MovementInput input = (MovementInput) (Object) this;
        if (!input.sneak) {
            input.moveStrafe *= 0.3f;
            input.moveForward *= 0.3f;
        }
        input.sneak = true;
    }
}
