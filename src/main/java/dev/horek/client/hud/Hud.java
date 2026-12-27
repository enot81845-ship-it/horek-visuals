package dev.horek.client.hud;

import dev.horek.client.Horek;
import dev.horek.client.Nav;
import dev.horek.events.Events;
import dev.horek.gps.Gps;
import java.time.Instant;
import dev.horek.client.gui.Draw;
import dev.horek.client.gui.HudEditorScreen;
import dev.horek.client.world.WorldEffects;
import dev.horek.core.Anim;
import dev.horek.core.ClickCounter;
import dev.horek.core.ColorUtil;
import dev.horek.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Hud {
    private Hud() {}

    /** Прямоугольник элемента на экране, нужен редактору HUD. */
    public record Box(int x, int y, int w, int h) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    public static final Map<String, Box> BOXES = new LinkedHashMap<>();

    private static final ClickCounter LEFT = new ClickCounter();
    private static final ClickCounter RIGHT = new ClickCounter();
    private static final Anim TARGET_FADE = new Anim(0);
    private static final Anim HEALTH = new Anim(1);
    private static LivingEntity shownTarget;

    public static void render(DrawContext c, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;
        if (client.currentScreen instanceof HudEditorScreen) return;
        vignette(c, client);
        crosshair(c, client);
        renderElements(c, client, false);
    }

    /** preview=true: редактор показывает все включённые элементы даже без данных. */
    public static void renderElements(DrawContext c, MinecraftClient client, boolean preview) {
        BOXES.clear();
        watermark(c);
        info(c, client);
        armor(c, client, preview);
        potions(c, client, preview);
        targetHud(c, client, preview);
        keystrokes(c, client);
        gps(c, client, preview);
        events(c, preview);
        stats(c, client);
        cooldowns(c, client, preview);
    }

    private static Box place(DrawContext c, Module m, int w, int h) {
        int x = (int) Math.round(m.num("x").get() * Math.max(0, c.getScaledWindowWidth() - w));
        int y = (int) Math.round(m.num("y").get() * Math.max(0, c.getScaledWindowHeight() - h));
        Box box = new Box(x, y, w, h);
        BOXES.put(m.id, box);
        return box;
    }

    private static void panel(DrawContext c, Box b) {
        Module theme = Horek.module("theme");
        long now = System.currentTimeMillis();
        Draw.rounded(c, b.x(), b.y(), b.w(), b.h(), theme.num("rounding").i(), theme.color("panel").get(now, 0));
        Draw.gradient(c, b.x() + 4, b.y(), b.w() - 8, 1, Horek.accent(0),
            theme.color("accent2").get(now, 0.25f));
    }

    private static void watermark(DrawContext c) {
        Module m = Horek.module("watermark");
        if (!m.enabled) return;
        String text = "Horek Visuals";
        Box b = place(c, m, Draw.width(text) + 12, 17);
        panel(c, b);
        int x = b.x() + 6;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            int color = ColorUtil.lerp(Horek.accent(0),
                Horek.module("theme").color("accent2").argb, i / (float) text.length());
            Draw.text(c, ch, x, b.y() + 5, color);
            x += Draw.width(ch);
        }
    }

    private static void gps(DrawContext c, MinecraftClient client, boolean preview) {
        Module m = Horek.module("gps");
        if (!m.enabled || Nav.gps == null) return;
        var p = Nav.gps.target();
        List<String> lines = new ArrayList<>();
        var player = client.player;
        lines.add("Курс: " + Gps.heading(player.getYaw()));
        if (p != null && p.world().equals(Nav.world())) {
            float a = Gps.arrow(p, player.getX(), player.getZ(), player.getYaw());
            String arrow = Math.abs(a) < 22 ? "↑" : Math.abs(a) > 158 ? "↓" : a > 0 ? "→" : "←";
            lines.add(arrow + " " + p.name() + "  " + Math.round(Gps.distance(p, player.getX(), player.getZ())) + " м");
            lines.add((int) p.x() + " " + (int) p.y() + " " + (int) p.z());
        } else if (p != null) {
            lines.add(p.name() + ": другое измерение");
        }
        list(c, m, lines);
    }

    private static void events(DrawContext c, boolean preview) {
        Module m = Horek.module("events");
        if (!m.enabled) return;
        Instant now = Instant.now();
        List<String> lines = new ArrayList<>();
        for (var n : Nav.EVENTS.upcoming(Nav.server(), now)) {
            if (lines.size() >= m.num("count").i()) break;
            lines.add(n.name() + "  " + Events.format(n.left(now)));
        }
        if (lines.isEmpty() && preview) lines.add("Ивенты: пример 12:45");
        if (!lines.isEmpty()) list(c, m, lines);
    }

    private static final long START = System.currentTimeMillis();

    private static void stats(DrawContext c, MinecraftClient client) {
        Module m = Horek.module("stats");
        if (!m.enabled) return;
        var p = client.player;
        List<String> lines = new ArrayList<>();
        if (m.bool("speed").value)
            lines.add(String.format("Скорость: %.1f б/с", Math.hypot(p.getX() - p.lastX, p.getZ() - p.lastZ) * 20));
        if (m.bool("biome").value) client.world.getBiome(p.getBlockPos()).getKey()
            .ifPresent(k -> lines.add("Биом: " + k.getValue().getPath()));
        if (m.bool("dimension").value)
            lines.add("Мир: " + client.world.getRegistryKey().getValue().getPath());
        if (m.bool("session").value) {
            long s = (System.currentTimeMillis() - START) / 1000;
            lines.add(String.format("В игре: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
        if (m.bool("totems").value) {
            int n = 0;
            var inv = p.getInventory();
            for (int i = 0; i < inv.size(); i++)
                if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) n += inv.getStack(i).getCount();
            lines.add("Тотемы: " + n);
        }
        if (!lines.isEmpty()) list(c, m, lines);
    }

    private static void cooldowns(DrawContext c, MinecraftClient client, boolean preview) {
        Module m = Horek.module("cooldowns");
        if (!m.enabled) return;
        var inv = client.player.getInventory();
        Map<String, Integer> found = new LinkedHashMap<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) continue;
            float left = client.player.getItemCooldownManager().getCooldownProgress(stack, 0);
            if (left > 0) found.put(stack.getName().getString(), Math.round(left * 100));
        }
        List<String> lines = new ArrayList<>();
        found.forEach((name, left) -> lines.add(name + "  " + left + "%"));
        if (lines.isEmpty() && preview) lines.add("Кулдаун 50%");
        if (!lines.isEmpty()) list(c, m, lines);
    }

    private static void list(DrawContext c, Module m, List<String> lines) {
        int w = lines.stream().mapToInt(Draw::width).max().orElse(0) + 12;
        Box b = place(c, m, w, lines.size() * 11 + 7);
        panel(c, b);
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), b.x() + 6, b.y() + 5 + i * 11, -1);
    }

    private static void info(DrawContext c, MinecraftClient client) {
        Module m = Horek.module("info");
        if (!m.enabled) return;
        List<String> lines = new ArrayList<>();
        if (m.bool("fps").value) lines.add("FPS: " + client.getCurrentFps());
        if (m.bool("ping").value && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            lines.add("Пинг: " + (entry == null ? 0 : entry.getLatency()) + " мс");
        }
        if (m.bool("coords").value) {
            lines.add(String.format("XYZ: %d %d %d [%s]", client.player.getBlockX(), client.player.getBlockY(),
                client.player.getBlockZ(), client.player.getHorizontalFacing().asString()));
        }
        if (lines.isEmpty()) return;
        int w = lines.stream().mapToInt(Draw::width).max().orElse(0) + 12;
        Box b = place(c, m, w, lines.size() * 11 + 7);
        panel(c, b);
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), b.x() + 6, b.y() + 5 + i * 11, -1);
    }

    private static void armor(DrawContext c, MinecraftClient client, boolean preview) {
        Module m = Horek.module("armorHud");
        if (!m.enabled) return;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        List<ItemStack> stacks = new ArrayList<>();
        for (EquipmentSlot slot : slots) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        if (stacks.isEmpty() && !preview) return;
        Box b = place(c, m, Math.max(1, stacks.size()) * 20 + 6, 30);
        panel(c, b);
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int x = b.x() + 5 + i * 20;
            c.drawItem(stack, x, b.y() + 3);
            if (stack.isDamageable()) {
                float left = 1 - stack.getDamage() / (float) stack.getMaxDamage();
                String text = Math.round(left * 100) + "";
                Draw.text(c, text, x + 8 - Draw.width(text) / 2, b.y() + 20,
                    ColorUtil.lerp(0xFFFF5566, 0xFF66FF99, left));
            }
        }
    }

    private static void potions(DrawContext c, MinecraftClient client, boolean preview) {
        Module m = Horek.module("potionHud");
        if (!m.enabled) return;
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance e : client.player.getStatusEffects()) {
            String time = e.isInfinite() ? "∞"
                : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            String level = e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "";
            lines.add(e.getEffectType().value().getName().getString() + level + "  " + time);
        }
        if (lines.isEmpty() && preview) lines.add("Скорость 2  1:30");
        if (lines.isEmpty()) return;
        int w = lines.stream().mapToInt(Draw::width).max().orElse(0) + 12;
        Box b = place(c, m, w, lines.size() * 11 + 7);
        panel(c, b);
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), b.x() + 6, b.y() + 5 + i * 11, -1);
    }

    private static void targetHud(DrawContext c, MinecraftClient client, boolean preview) {
        Module m = Horek.module("targetHud");
        if (!m.enabled) return;
        LivingEntity current = WorldEffects.target();
        if (current != null) shownTarget = current;
        long now = System.currentTimeMillis();
        float speed = 10 * Horek.module("theme").num("animSpeed").f();
        float fade = TARGET_FADE.update(current != null || preview ? 1 : 0, speed, now);
        LivingEntity t = preview ? client.player : shownTarget;
        if (fade <= 0.02f || t == null) return;

        float scale = m.num("scale").f() * (0.85f + 0.15f * fade);
        int w = 140, h = 40;
        Box b = place(c, m, Math.round(w * scale), Math.round(h * scale));
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(b.x(), b.y());
        c.getMatrices().scale(scale, scale);

        Module theme = Horek.module("theme");
        Draw.rounded(c, 0, 0, w, h, theme.num("rounding").i(),
            ColorUtil.withAlpha(theme.color("panel").get(now, 0), fade));
        float ratio = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
        float shown = HEALTH.update(ratio, speed * 0.7f, now);
        int text = ColorUtil.withAlpha(-1, fade);
        String name = client.textRenderer.trimToWidth(t.getName().getString(), w - 16);
        Draw.text(c, name, 8, 6, text);
        Draw.text(c, String.format("%.1f HP  броня %d  %.1f м", t.getHealth() + t.getAbsorptionAmount(),
            t.getArmor(), client.player.distanceTo(t)), 8, 17, ColorUtil.withAlpha(0xFFB8B8C8, fade));
        Draw.rounded(c, 8, 30, w - 16, 5, 2, ColorUtil.withAlpha(0xFF2A2A38, fade));
        int bar = Math.round((w - 16) * shown);
        if (bar > 0) {
            Draw.gradient(c, 8, 30, bar, 5, ColorUtil.withAlpha(Horek.accent(0), fade),
                ColorUtil.withAlpha(theme.color("accent2").get(now, 0.25f), fade));
        }
        c.getMatrices().popMatrix();
    }

    private static void keystrokes(DrawContext c, MinecraftClient client) {
        Module m = Horek.module("keystrokes");
        if (!m.enabled) return;
        GameOptions o = client.options;
        long now = System.currentTimeMillis();
        LEFT.sample(o.attackKey.isPressed(), now);
        RIGHT.sample(o.useKey.isPressed(), now);
        Box b = place(c, m, 64, 76);
        key(c, b.x() + 22, b.y(), 20, "W", o.forwardKey);
        key(c, b.x(), b.y() + 22, 20, "A", o.leftKey);
        key(c, b.x() + 22, b.y() + 22, 20, "S", o.backKey);
        key(c, b.x() + 44, b.y() + 22, 20, "D", o.rightKey);
        boolean cps = m.bool("cps").value;
        key(c, b.x(), b.y() + 44, 31, cps ? "L " + LEFT.cps(now) : "L", o.attackKey);
        key(c, b.x() + 33, b.y() + 44, 31, cps ? "R " + RIGHT.cps(now) : "R", o.useKey);
        key(c, b.x(), b.y() + 66, 64, "___", o.jumpKey);
    }

    private static void key(DrawContext c, int x, int y, int w, String label, KeyBinding binding) {
        boolean down = binding.isPressed();
        int h = label.equals("___") ? 10 : 20;
        Draw.rounded(c, x, y, w, h, 3,
            down ? ColorUtil.withAlpha(Horek.accent(0), 0.85f) : Horek.module("theme").color("panel").argb);
        Draw.text(c, label, x + (w - Draw.width(label)) / 2, y + (h - 8) / 2, -1);
    }

    private static void vignette(DrawContext c, MinecraftClient client) {
        Module m = Horek.module("vignette");
        if (!m.enabled) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        int tint = m.color("tint").get(now, 0);
        if ((tint >>> 24) > 0) c.fill(0, 0, w, h, tint);

        int color = m.color("color").get(now, 0);
        if (m.bool("lowHealth").value && client.player.getHealth() <= 6) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(now / 160.0);
            color = ColorUtil.lerp(color, 0xC0C00020, pulse);
        }
        int clear = color & 0xFFFFFF;
        int edge = Math.max(1, Math.round(Math.min(w, h) * m.num("size").f()));
        c.fillGradient(0, 0, w, edge, color, clear);
        c.fillGradient(0, h - edge, w, h, clear, color);
        for (int i = 0; i < edge; i += 2) {
            int side = ColorUtil.lerp(color, clear, i / (float) edge);
            c.fill(i, 0, i + 2, h, side);
            c.fill(w - i - 2, 0, w - i, h, side);
        }
    }

    /** Заменяет стандартный прицел, см. InGameHudMixin. */
    private static void crosshair(DrawContext c, MinecraftClient client) {
        Module m = Horek.module("crosshair");
        if (!m.enabled || !client.options.getPerspective().isFirstPerson() || client.currentScreen != null) return;
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        int color = m.color("color").get(System.currentTimeMillis(), 0);
        int len = m.num("length").i(), t = m.num("thickness").i(), gap = m.num("gap").i();
        if (m.bool("dynamic").value) {
            gap += Math.round((1 - client.player.getAttackCooldownProgress(0)) * 6);
        }
        int half = t / 2;
        switch (m.mode("style").index()) {
            case 1 -> Draw.rounded(c, cx - t, cy - t, t * 2, t * 2, t, color);
            case 2 -> {
                int r = gap + len;
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
                    c.fill(x - half, y - half, x - half + t, y - half + t, color);
                }
            }
            default -> {
                c.fill(cx - half, cy - gap - len, cx - half + t, cy - gap, color);
                c.fill(cx - half, cy + gap + 1, cx - half + t, cy + gap + 1 + len, color);
                c.fill(cx - gap - len, cy - half, cx - gap, cy - half + t, color);
                c.fill(cx + gap + 1, cy - half, cx + gap + 1 + len, cy - half + t, color);
            }
        }
    }
}
