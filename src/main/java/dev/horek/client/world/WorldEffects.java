package dev.horek.client.world;

import dev.horek.client.Horek;
import dev.horek.core.ColorUtil;
import dev.horek.core.Module;
import dev.horek.core.Particles;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Все эффекты в мире: сбор событий в тиках, отрисовка в кадре. */
public final class WorldEffects {
    private WorldEffects() {}

    private record Ring(Vec3d pos, long born, long lifeMs, float radius, float width, int color) {}
    private record Number(Vec3d pos, long born, String text) {}

    private static final Particles SPARKS = new Particles();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final List<Number> NUMBERS = new ArrayList<>();
    private static final ArrayDeque<Vec3d> TRAIL = new ArrayDeque<>();

    private static ClientWorld lastWorld;
    private static LivingEntity target;
    private static long targetUntil;
    private static float lastHealth;
    private static boolean wasOnGround = true;

    /** Текущая цель для маркера и Target HUD, или null. */
    public static LivingEntity target() {
        return target != null && System.currentTimeMillis() < targetUntil && !target.isRemoved() ? target : null;
    }

    public static void onAttack(PlayerEntity player, Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) return;
        long now = System.currentTimeMillis();
        if (living != target) lastHealth = living.getHealth();
        target = living;
        targetUntil = now + (long) (Horek.module("targetMarker").num("holdTime").get() * 1000);

        Module m = Horek.module("hitParticles");
        if (!m.enabled) return;
        boolean crit = player.fallDistance > 0 && !player.isOnGround() && !player.isClimbing()
            && !player.isTouchingWater() && !player.hasVehicle() && !player.isSprinting()
            && !player.hasStatusEffect(StatusEffects.BLINDNESS)
            && player.getAttackCooldownProgress(0.5f) > 0.9f;
        SPARKS.burst(living.getX(), living.getY() + living.getHeight() * 0.6, living.getZ(),
            m.num("count").i(), 3.0,
            m.color(crit ? "critColor" : "color").get(now, 0),
            m.mode("shape").index(), m.num("size").f(),
            (long) (m.num("life").get() * 1000), now);
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (client.world != lastWorld) {
            lastWorld = client.world;
            SPARKS.clear();
            RINGS.clear();
            NUMBERS.clear();
            TRAIL.clear();
            target = null;
        }
        if (player == null || client.world == null || client.isPaused()) return;
        long now = System.currentTimeMillis();

        Module jump = Horek.module("jumpCircles");
        if (jump.enabled && wasOnGround && !player.isOnGround() && player.getVelocity().y > 0) {
            RINGS.add(new Ring(new Vec3d(player.getX(), player.lastRenderY + 0.03, player.getZ()), now,
                (long) (jump.num("life").get() * 1000), jump.num("radius").f(), jump.num("width").f(),
                jump.color("color").get(now, 0)));
        }
        wasOnGround = player.isOnGround();

        Module trail = Horek.module("trail");
        if (trail.enabled) {
            TRAIL.addFirst(player.getEntityPos());
            while (TRAIL.size() > trail.num("length").i()) TRAIL.removeLast();
        } else {
            TRAIL.clear();
        }

        if (target != null) watchTarget(player, now);
    }

    private static void watchTarget(ClientPlayerEntity player, long now) {
        float health = target.getHealth();
        Module numbers = Horek.module("damageNumbers");
        if (numbers.enabled && health < lastHealth - 0.05f) {
            NUMBERS.add(new Number(target.getEntityPos().add(0, target.getHeight() + 0.2, 0), now,
                String.format(java.util.Locale.ROOT, "%.1f", lastHealth - health)));
        }
        lastHealth = health;

        if (target.isDead() && now < targetUntil) {
            Module kill = Horek.module("killEffect");
            if (kill.enabled) {
                float k = kill.num("intensity").f();
                int color = kill.color("color").get(now, 0);
                SPARKS.burst(target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(),
                    Math.round(50 * k), 4.5, color, 1, 0.12f, 1200, now);
                RINGS.add(new Ring(target.getEntityPos().add(0, 0.05, 0), now, 900, 2.2f * k, 0.5f, color));
                if (kill.bool("sound").value) player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 0.6f);
            }
            target = null;
        } else if (now >= targetUntil || target.isRemoved()) {
            target = null;
        }
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (player == null || client.world == null || matrices == null || consumers == null) return;

        Camera camera = client.gameRenderer.getCamera();
        Vec3d cam = camera.getCameraPos();
        float delta = client.getRenderTickCounter().getTickProgress(false);
        long now = System.currentTimeMillis();
        boolean thirdPerson = !client.options.getPerspective().isFirstPerson();

        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = matrices.peek().getPositionMatrix();

        // каждый слой заполняется целиком до запроса следующего
        Geo normal = new Geo(consumers.getBuffer(RenderLayers.debugQuads()), false);
        renderTrail(normal, m, player, delta, now, thirdPerson);
        renderHat(normal, m, player, delta, now, thirdPerson);

        Geo light = new Geo(consumers.getBuffer(RenderLayers.lightning()), true);
        renderRings(light, m, now);
        renderMarker(light, m, delta, now);

        SPARKS.update(now);
        boolean glow = Horek.module("hitParticles").bool("glow").value;
        Geo sparks = new Geo(consumers.getBuffer(glow ? RenderLayers.lightning() : RenderLayers.debugQuads()), glow);
        renderSparks(sparks, matrices, camera, now);

        renderNumbers(client, consumers, matrices, camera, now);
        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) immediate.draw();
    }

    private static void renderTrail(Geo g, Matrix4f m, ClientPlayerEntity player, float delta, long now, boolean third) {
        Module module = Horek.module("trail");
        if (!module.enabled || TRAIL.size() < 2 || (!third && !module.bool("firstPerson").value)) return;
        double height = module.num("height").get();
        List<Vec3d> points = new ArrayList<>(TRAIL);
        points.set(0, player.getLerpedPos(delta));
        for (int i = 0; i + 1 < points.size(); i++) {
            Vec3d a = points.get(i), b = points.get(i + 1);
            // телепорт: не соединяем далёкие точки
            if (a.squaredDistanceTo(b) > 16) continue;
            int base = module.color("color").get(now, i * 0.03f);
            int ca = ColorUtil.withAlpha(base, 1f - i / (float) points.size());
            int cb = ColorUtil.withAlpha(base, 1f - (i + 1) / (float) points.size());
            g.vertex(m, a.x, a.y + 0.05, a.z, ca);
            g.vertex(m, a.x, a.y + 0.05 + height, a.z, ca);
            g.vertex(m, b.x, b.y + 0.05 + height, b.z, cb);
            g.vertex(m, b.x, b.y + 0.05, b.z, cb);
        }
    }

    private static void renderHat(Geo g, Matrix4f m, ClientPlayerEntity player, float delta, long now, boolean third) {
        Module module = Horek.module("chinaHat");
        if (!module.enabled || !third || player.isInvisible()) return;
        Vec3d p = player.getLerpedPos(delta);
        double base = p.y + player.getHeight() + 0.02;
        double top = base + module.num("height").get();
        double r = module.num("radius").get();
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48, b = Math.PI * 2 * (i + 1) / 48;
            int color = module.color("color").get(now, i / 48f);
            g.vertex(m, p.x, top, p.z, color);
            g.vertex(m, p.x + Math.cos(a) * r, base, p.z + Math.sin(a) * r, color);
            g.vertex(m, p.x + Math.cos(b) * r, base, p.z + Math.sin(b) * r, color);
            g.vertex(m, p.x, top, p.z, color);
        }
    }

    private static void renderRings(Geo g, Matrix4f m, long now) {
        for (Iterator<Ring> it = RINGS.iterator(); it.hasNext();) {
            Ring ring = it.next();
            float t = (now - ring.born) / (float) ring.lifeMs;
            if (t >= 1) {
                it.remove();
                continue;
            }
            double r = ring.radius * dev.horek.core.Anim.easeOut(t);
            g.ring(m, ring.pos.x, ring.pos.y, ring.pos.z, Math.max(0, r - ring.width), r,
                ColorUtil.withAlpha(ring.color, 0), ColorUtil.withAlpha(ring.color, 1 - t));
        }
    }

    private static void renderMarker(Geo g, Matrix4f m, float delta, long now) {
        Module module = Horek.module("targetMarker");
        LivingEntity t = target();
        if (!module.enabled || t == null) return;
        Vec3d p = t.getLerpedPos(delta);
        double phase = (now % 1_000_000) / 1000.0 * module.num("speed").get() * 3;
        double r = t.getWidth() * 0.85;
        double y = p.y + (Math.sin(phase) * 0.5 + 0.5) * t.getHeight();
        int color = module.color("color").get(now, 0);
        for (int i = 0; i < 5; i++) {
            double trailY = p.y + (Math.sin(phase - i * 0.18) * 0.5 + 0.5) * t.getHeight();
            double yy = i == 0 ? y : trailY;
            int c = ColorUtil.withAlpha(color, 1f - i * 0.2f);
            g.ring(m, p.x, yy, p.z, r - 0.04, r + 0.04, c, c);
        }
    }

    private static void renderSparks(Geo g, MatrixStack matrices, Camera camera, long now) {
        for (Particles.P p : SPARKS.all()) {
            float age = p.age(now);
            int color = ColorUtil.withAlpha(p.color, 1 - age * age);
            float s = p.size * (1 - age * 0.5f);
            matrices.push();
            matrices.translate(p.x, p.y, p.z);
            matrices.multiply(camera.getRotation());
            Matrix4f m = matrices.peek().getPositionMatrix();
            if (p.shape == 1) {
                // звезда из двух вытянутых ромбов
                diamond(g, m, s * 1.6f, s * 0.35f, color);
                diamond(g, m, s * 0.35f, s * 1.6f, color);
            } else if (p.shape == 2) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12, b = Math.PI * 2 * (i + 1) / 12;
                    g.vertex(m, Math.cos(a) * s, Math.sin(a) * s, 0, color);
                    g.vertex(m, Math.cos(a) * s * 0.65, Math.sin(a) * s * 0.65, 0, color);
                    g.vertex(m, Math.cos(b) * s * 0.65, Math.sin(b) * s * 0.65, 0, color);
                    g.vertex(m, Math.cos(b) * s, Math.sin(b) * s, 0, color);
                }
            } else {
                diamond(g, m, s * 0.7f, s * 0.7f, color);
            }
            matrices.pop();
        }
    }

    private static void diamond(Geo g, Matrix4f m, float w, float h, int color) {
        g.vertex(m, -w, 0, 0, color);
        g.vertex(m, 0, -h, 0, color);
        g.vertex(m, w, 0, 0, color);
        g.vertex(m, 0, h, 0, color);
    }

    private static void renderNumbers(MinecraftClient client, VertexConsumerProvider consumers, MatrixStack matrices, Camera camera, long now) {
        NUMBERS.removeIf(n -> now - n.born > 1000);
        Module module = Horek.module("damageNumbers");
        if (!module.enabled || NUMBERS.isEmpty()) return;
        float scale = 0.025f * module.num("scale").f();
        for (Number n : NUMBERS) {
            float t = (now - n.born) / 1000f;
            int color = ColorUtil.withAlpha(module.color("color").get(now, 0), 1 - t * t);
            if ((color >>> 24) < 8) continue;
            matrices.push();
            matrices.translate(n.pos.x, n.pos.y + dev.horek.core.Anim.easeOut(t) * 0.7, n.pos.z);
            matrices.multiply(camera.getRotation());
            matrices.scale(scale, -scale, scale);
            client.textRenderer.draw(n.text, -client.textRenderer.getWidth(n.text) / 2f, 0, color, true,
                matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
            matrices.pop();
        }
    }
}
