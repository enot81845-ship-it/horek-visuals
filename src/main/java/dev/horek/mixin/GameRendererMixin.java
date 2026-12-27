package dev.horek.mixin;

import dev.horek.client.Horek;
import dev.horek.core.Anim;
import dev.horek.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique
    private final Anim horek$zoom = new Anim(1);

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void horek$applyZoom(Camera camera, float tickDelta, boolean changingFov,
                                  CallbackInfoReturnable<Float> cir) {
        // changingFov=false - это рука, её не масштабируем
        if (!changingFov) return;
        Module m = Horek.module("zoom");
        boolean active = m.enabled && MinecraftClient.getInstance().currentScreen == null
            && Horek.zoomKey.isPressed();
        float divisor = horek$zoom.update(active ? m.num("factor").f() : 1f,
            m.num("smooth").f(), System.currentTimeMillis());
        if (divisor > 1.001f) cir.setReturnValue(cir.getReturnValueF() / divisor);
    }
}
