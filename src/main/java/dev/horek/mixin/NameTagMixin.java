package dev.horek.mixin;

import dev.horek.client.Horek;
import dev.horek.client.Nav;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void horek$mascot(CallbackInfoReturnable<Text> cir) {
        if ((Object) this instanceof AbstractClientPlayerEntity player && Horek.module("mascot").enabled
                && Nav.hasMascot(player.getName().getString()))
            cir.setReturnValue(Text.literal("\uE8A7 ").append(cir.getReturnValue()));
    }
}
