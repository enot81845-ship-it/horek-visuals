package dev.horek.client.gui;

import dev.horek.client.Horek;
import dev.horek.client.hud.Hud;
import dev.horek.core.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Map;

/** Перетаскивание элементов HUD мышью. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private String dragging;
    private double grabX, grabY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        if (client.player != null) Hud.renderElements(c, client, true);
        for (Hud.Box b : Hud.BOXES.values()) c.drawStrokedRectangle(b.x() - 1, b.y() - 1, b.w() + 2, b.h() + 2, Horek.accent(0));
        String hint = client.player == null ? "Зайдите в мир, чтобы настроить HUD" : "Тяните элементы. ESC - назад";
        Draw.text(c, hint, (width - Draw.width(hint)) / 2, 6, -1);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            for (Map.Entry<String, Hud.Box> e : Hud.BOXES.entrySet()) {
                if (e.getValue().contains(mx, my)) {
                    dragging = e.getKey();
                    grabX = mx - e.getValue().x();
                    grabY = my - e.getValue().y();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        double mx = click.x(), my = click.y();
        Hud.Box b = dragging == null ? null : Hud.BOXES.get(dragging);
        if (b == null) return false;
        Module m = Horek.module(dragging);
        m.num("x").set((mx - grabX) / Math.max(1, width - b.w()));
        m.num("y").set((my - grabY) / Math.max(1, height - b.h()));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public void close() {
        Horek.CONFIGS.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
