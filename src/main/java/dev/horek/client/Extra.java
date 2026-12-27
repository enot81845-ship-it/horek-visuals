package dev.horek.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.sound.SoundEvents;

/** Звук удара, частицы мира и нимб. */
public final class Extra {
    private Extra() {}

    private static int age;

    public static void hit(ClientPlayerEntity player) {
        var m = Horek.module("hitSound");
        if (!m.enabled) return;
        var sound = m.mode("type").index() == 0
            ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : SoundEvents.ENTITY_ARROW_HIT_PLAYER;
        player.playSound(sound, m.num("volume").f(), m.num("pitch").f());
    }

    public static void tick(MinecraftClient client) {
        var player = client.player;
        if (player == null || client.world == null || client.isPaused()) return;
        age++;
        var world = Horek.module("worldParticles");
        if (world.enabled) {
            SimpleParticleType type = switch (world.mode("type").index()) {
                case 1 -> ParticleTypes.END_ROD;
                case 2 -> ParticleTypes.CHERRY_LEAVES;
                default -> ParticleTypes.SNOWFLAKE;
            };
            var r = client.world.random;
            for (int i = 0; i < world.num("count").i(); i++) {
                client.world.addParticleClient(type,
                    player.getX() + r.nextDouble() * 24 - 12,
                    player.getY() + r.nextDouble() * 8,
                    player.getZ() + r.nextDouble() * 24 - 12,
                    0, -0.02, 0);
            }
        }
        if (Horek.module("nimbus").enabled && !client.options.getPerspective().isFirstPerson()) {
            double a = age * 0.35;
            client.world.addParticleClient(ParticleTypes.END_ROD,
                player.getX() + Math.cos(a) * 0.4, player.getY() + player.getHeight() + 0.3,
                player.getZ() + Math.sin(a) * 0.4, 0, 0, 0);
        }
    }
}
