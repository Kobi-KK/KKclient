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
 * Toggle Sneak and movement modules.
 *
 * Vanilla fills {@link MovementInput} from the keys here, right before the
 * player moves. Toggle Sneak keeps sneak held and applies the same 0.3 walk
 * speed multiplier vanilla uses, but only when the key was not already down
 * (otherwise it would be applied twice). The same point is used by Auto Walk
 * and Safe Walk: applying them in the client tick instead would be overwritten
 * by this method before the player ever moves.
 *
 * The fields are read through the public {@link MovementInput} superclass
 * instead of {@code @Shadow}: the mixin class is not a real subclass, but the
 * runtime target always is, so the cast is safe and avoids relying on shadow
 * resolution for inherited fields.
 */
@Mixin(MovementInputFromOptions.class)
public class MixinMovementInputFromOptions {

    @Inject(method = "updatePlayerMoveState", at = @At("RETURN"))
    private void kkclient$movementInput(CallbackInfo ci) {
        MovementInput input = (MovementInput) (Object) this;
        if (ModuleManager.isEnabled("togglesneak")
                && ClientEvents.toggleSneakActive()) {
            if (!input.sneak) {
                input.moveStrafe *= 0.3f;
                input.moveForward *= 0.3f;
            }
            input.sneak = true;
        }
        ClientEvents.applyMovementInput(input);
    }
}
