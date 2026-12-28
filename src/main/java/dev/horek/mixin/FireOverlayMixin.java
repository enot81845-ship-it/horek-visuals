package dev.horek.mixin;

import dev.horek.client.Horek;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.hud.InGameOverlayRenderer.class)
public class FireOverlayMixin {
    @Unique
    private static MatrixStack horek$pushed;

    @ModifyVariable(method = "renderFireOverlay", at = @At("HEAD"), argsOnly = true, require = 0)
    private static MatrixStack horek$lower(MatrixStack matrices) {
        var m = Horek.module("lowFire");
        if (m.enabled) {
            matrices.push();
            matrices.translate(0.0f, -m.num("height").f(), 0.0f);
            horek$pushed = matrices;
        }
        return matrices;
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"), require = 0)
    private static void horek$restore(CallbackInfo ci) {
        if (horek$pushed != null) {
            horek$pushed.pop();
            horek$pushed = null;
        }
    }
}
