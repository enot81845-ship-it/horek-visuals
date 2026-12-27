package dev.horek.mixin;

import dev.horek.client.Horek;
import dev.horek.core.Module;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.Properties.class)
public abstract class ClientWorldPropertiesMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void horek$time(CallbackInfoReturnable<Long> cir) {
        Module m = Horek.module("timeChanger");
        if (m.enabled) cir.setReturnValue((long) m.num("time").i());
    }
}
