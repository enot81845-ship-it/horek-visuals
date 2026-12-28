package dev.horek.client.gui;

import dev.horek.client.Horek;
import dev.horek.core.Anim;
import dev.horek.core.ColorUtil;
import dev.horek.core.Configs;
import dev.horek.core.Module;
import dev.horek.core.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/** Главное меню: категории слева, карточки модулей справа. */
public final class MenuScreen extends Screen {
    private static final String[] TABS = {"Мир", "Экран", "HUD", "Тема", "Пресеты"};
    private static final String[][] ICONS = {
        {"  ###  ", " # # # ", "#  #  #", "#######", "#  #  #", " # # # ", "  ###  "},
        {"#######", "#     #", "#  #  #", "# ### #", "#  #  #", "#     #", "#######"},
        {"###    ", "###    ", "       ", "    ###", "    ###", "       ", "###    "},
        {"  ###  ", " ## ## ", "## # ##", "#     #", "## # ##", " ####  ", "  ##   "},
        {"#######", "#     #", "# ### #", "#     #", "# ### #", "#     #", "#######"}};

    /** Область клика: строится заново каждый кадр вместе с отрисовкой. */
    private record Hit(int x, int y, int w, int h, int button, BiConsumer<Double, Double> action, boolean drag) {}

    private static int tab;
    private static final Set<String> OPEN = new HashSet<>();

    private final List<Hit> hits = new ArrayList<>();
    private final Map<Object, Anim> anims = new HashMap<>();
    private final Anim appear = new Anim(0);
    private final Anim scroll = new Anim(0);
    private float scrollTarget;
    private int contentHeight, viewTop, viewBottom;
    private Hit dragging;
    private Setting.Color picking;
    private float hue, sat, val;
    private String presetName = "";
    private String status = "";

    public MenuScreen() {
        super(Text.literal("Horek Visuals"));
    }

    private float speed() { return 14 * Horek.module("theme").num("animSpeed").f(); }

    private float anim(Object key, float target) {
        return anims.computeIfAbsent(key, k -> new Anim(target)).update(target, speed(), System.currentTimeMillis());
    }

    private void click(int x, int y, int w, int h, int button, BiConsumer<Double, Double> action, boolean drag) {
        hits.add(new Hit(x, y, w, h, button, action, drag));
    }

    private void click(int x, int y, int w, int h, Runnable action) {
        click(x, y, w, h, 0, (a, b) -> action.run(), false);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        var ny = Horek.module("newYear");
        if (ny.enabled) Snow.render(c, width, height, ny.num("flakes").i());
        hits.clear();
        long now = System.currentTimeMillis();
        float open = Anim.easeOut(appear.update(1, speed() * 0.6f, now));
        int w = Math.min(440, width - 16), h = Math.min(280, height - 16);
        int x = (width - w) / 2, y = (height - h) / 2 + Math.round((1 - open) * 30);
        Module theme = Horek.module("theme");
        int accent = Horek.accent(0);

        Draw.rounded(c, x - 1, y - 1, w + 2, h + 2, 9, accent);
        Draw.rounded(c, x, y, w, h, 8, 0xF0101018);
        Draw.rounded(c, x, y, 88, h, 8, 0xFF161622);
        Draw.gradient(c, x + 8, y, w - 16, 2, accent, theme.color("accent2").get(now, 0.25f));
        if (h >= 240 && Horek.module("mascot").enabled) Mascot.draw(c, x + 20, y + h - 82, 3);
        Draw.text(c, "HOREK", x + 12, y + 12, accent);
        Draw.text(c, "visuals", x + 12, y + 23, theme.color("accent2").get(now, 0.25f));

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 42 + i * 24, index = i;
            float a = anim("tab" + i, tab == i ? 1 : 0);
            Draw.rounded(c, x + 6, ty, 76, 20, 5, ColorUtil.withAlpha(accent, a * 0.3f));
            int color = ColorUtil.lerp(0xFF9090A8, 0xFFFFFFFF, a);
            Draw.icon(c, ICONS[i], x + 13, ty + 6, color);
            Draw.text(c, TABS[i], x + 26, ty + 6, color);
            click(x + 6, ty, 76, 20, () -> {
                tab = index;
                scrollTarget = 0;
                picking = null;
            });
        }
        Draw.rounded(c, x + 6, y + h - 26, 76, 20, 5, 0xFF222232);
        Draw.text(c, "Правка HUD", x + 44 - Draw.width("Правка HUD") / 2, y + h - 20, -1);
        click(x + 6, y + h - 26, 76, 20, () -> client.setScreen(new HudEditorScreen(this)));

        int left = x + 96, right = x + w - 8;
        viewTop = y + 8;
        viewBottom = y + h - 8;
        c.enableScissor(left, viewTop, right, viewBottom);
        int cy = viewTop - Math.round(scroll.update(scrollTarget, speed(), now));
        int start = cy;
        if (picking != null) cy = picker(c, left, right, cy);
        else if (tab == 4) cy = presets(c, left, right, cy);
        else cy = modules(c, left, right, cy);
        c.disableScissor();
        contentHeight = cy - start;
        scrollTarget = Math.max(0, Math.min(scrollTarget, contentHeight - (viewBottom - viewTop)));
    }

    /** Клик внутри прокручиваемой области: обрезается по видимой части. */
    private void area(int x, int y, int w, int h, int button, BiConsumer<Double, Double> action, boolean drag) {
        int top = Math.max(y, viewTop), bottom = Math.min(y + h, viewBottom);
        if (bottom > top) click(x, top, w, bottom - top, button, action, drag);
    }

    private void button(DrawContext c, int x, int y, int w, String label, Runnable action) {
        Draw.rounded(c, x, y, w, 18, 4, 0xFF2A2A3E);
        Draw.text(c, label, x + (w - Draw.width(label)) / 2, y + 5, -1);
        area(x, y, w, 18, 0, (a, b) -> action.run(), false);
    }

    private void toggle(DrawContext c, int x, int y, Object key, boolean on) {
        float a = anim(key, on ? 1 : 0);
        Draw.rounded(c, x, y, 22, 12, 6, ColorUtil.lerp(0xFF3A3A4C, Horek.accent(0), a));
        Draw.rounded(c, x + 2 + Math.round(10 * a), y + 2, 8, 8, 4, -1);
    }

    private int modules(DrawContext c, int left, int right, int y) {
        for (Module m : Horek.CATALOG.modules) {
            if (m.category.ordinal() != tab) continue;
            boolean isTheme = m.category == Module.Category.THEME;
            boolean expanded = isTheme || OPEN.contains(m.id);
            Draw.rounded(c, left, y, right - left, 28, 5, 0xFF1C1C2A);
            if (!isTheme && m.enabled) Draw.rounded(c, left, y + 5, 3, 18, 1, Horek.accent(0));
            Draw.text(c, m.name, left + 8, y + 5, -1);
            Draw.text(c, textRenderer.trimToWidth(m.description, right - left - 44), left + 8, y + 16, 0xFF77778C);
            if (!isTheme) {
                toggle(c, right - 30, y + 8, m, m.enabled);
                // порядок важен: переключатель перекрывает карточку
                area(left, y, right - left - 36, 28, 0, (a, b) -> {
                    if (!OPEN.remove(m.id)) OPEN.add(m.id);
                }, false);
                area(right - 34, y, 34, 28, 0, (a, b) -> m.enabled = !m.enabled, false);
            }
            y += 30;
            if (expanded) {
                for (Setting s : m.settings.values()) {
                    if (!s.hidden) y = row(c, s, left + 8, right - 6, y);
                }
                button(c, left + 8, y, 70, "Сбросить", () -> {
                    boolean on = m.enabled;
                    m.reset();
                    m.enabled = on;
                });
                y += 22;
            }
            y += 4;
        }
        return y;
    }

    private int row(DrawContext c, Setting s, int left, int right, int y) {
        Draw.text(c, s.name, left, y + 5, 0xFFC8C8D8);
        if (s instanceof Setting.Bool b) {
            toggle(c, right - 24, y + 3, s, b.value);
            area(right - 28, y, 28, 18, 0, (a, d) -> b.value = !b.value, false);
        } else if (s instanceof Setting.Num n) {
            int sw = 90, sx = right - sw;
            String value = n.step >= 1 ? String.valueOf(n.i()) : String.format("%.2f", n.get());
            Draw.text(c, value, sx - 6 - Draw.width(value), y + 5, -1);
            Draw.rounded(c, sx, y + 7, sw, 4, 2, 0xFF3A3A4C);
            int fill = (int) Math.round(sw * n.fraction());
            Draw.rounded(c, sx, y + 7, fill, 4, 2, Horek.accent(0));
            Draw.rounded(c, sx + fill - 3, y + 5, 7, 8, 3, -1);
            area(sx - 4, y, sw + 8, 18, 0, (mx, my) -> n.set(n.min + (n.max - n.min) * (mx - sx) / sw), true);
        } else if (s instanceof Setting.Mode mode) {
            int bw = 70;
            Draw.rounded(c, right - bw, y + 1, bw, 16, 4, 0xFF2A2A3E);
            Draw.text(c, mode.get(), right - bw / 2 - Draw.width(mode.get()) / 2, y + 5, -1);
            area(right - bw, y, bw, 18, 0, (a, b) -> mode.cycle(1), false);
            area(right - bw, y, bw, 18, 1, (a, b) -> mode.cycle(-1), false);
        } else if (s instanceof Setting.Color color) {
            Draw.rounded(c, right - 25, y + 2, 24, 14, 4, 0xFFFFFFFF);
            Draw.rounded(c, right - 24, y + 3, 22, 12, 3, 0xFF000000 | color.get(System.currentTimeMillis(), 0));
            area(right - 28, y, 28, 18, 0, (a, b) -> startPicking(color), false);
        }
        return y + 20;
    }

    private void startPicking(Setting.Color color) {
        picking = color;
        float[] hsv = ColorUtil.toHsv(color.argb);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        scrollTarget = 0;
    }

    private void applyPick() {
        picking.argb = ColorUtil.hsv(hue, sat, val, picking.argb >>> 24);
    }

    private static float unit(double v) { return (float) Math.max(0, Math.min(1, v)); }

    private int picker(DrawContext c, int left, int right, int y) {
        Setting.Color color = picking;
        int w = right - left - 16, x = left + 8, h = 100;
        Draw.text(c, color.name, x, y + 4, -1);
        y += 18;
        final int sy = y;
        for (int i = 0; i < w; i += 3) {
            c.fillGradient(x + i, y, x + Math.min(w, i + 3), y + h,
                ColorUtil.hsv(hue, i / (float) w, 1, 255), 0xFF000000);
        }
        int px = x + Math.round(sat * (w - 1)), py = y + Math.round((1 - val) * (h - 1));
        c.drawStrokedRectangle(px - 3, py - 3, 7, 7, -1);
        area(x, y, w, h, 0, (mx, my) -> {
            sat = unit((mx - x) / w);
            val = 1 - unit((my - sy) / h);
            applyPick();
        }, true);
        y += h + 8;

        for (int i = 0; i < w; i += 2) {
            c.fill(x + i, y, x + Math.min(w, i + 2), y + 10, ColorUtil.hsv(i / (float) w, 1, 1, 255));
        }
        c.fill(x + Math.round(hue * (w - 2)), y - 2, x + Math.round(hue * (w - 2)) + 2, y + 12, -1);
        area(x, y - 2, w, 14, 0, (mx, my) -> {
            hue = Math.min(0.999f, unit((mx - x) / w));
            applyPick();
        }, true);
        y += 18;

        int rgb = color.argb & 0xFFFFFF;
        Draw.gradient(c, x, y, w, 10, rgb, 0xFF000000 | rgb);
        int ax = x + Math.round((color.argb >>> 24) / 255f * (w - 2));
        c.fill(ax, y - 2, ax + 2, y + 12, -1);
        area(x, y - 2, w, 14, 0, (mx, my) ->
            color.argb = (color.argb & 0xFFFFFF) | (Math.round(unit((mx - x) / w) * 255) << 24), true);
        y += 18;

        Draw.text(c, "Радуга", x, y + 5, -1);
        toggle(c, x + 46, y + 3, "rainbow", color.rainbow);
        area(x + 42, y, 30, 18, 0, (a, b) -> color.rainbow = !color.rainbow, false);
        button(c, x + w - 60, y, 60, "Готово", () -> picking = null);
        return y + 22;
    }

    private int presets(DrawContext c, int left, int right, int y) {
        Draw.text(c, "Встроенные", left + 4, y + 4, 0xFF9090A8);
        y += 18;
        for (int i = 0; i < Configs.BUILTIN.length; i++) {
            int index = i;
            button(c, left, y, right - left, Configs.BUILTIN[i], () -> {
                Horek.CONFIGS.applyBuiltin(index);
                status = "Применён: " + Configs.BUILTIN[index];
            });
            y += 21;
        }
        Draw.text(c, "Свои (введите имя)", left + 4, y + 6, 0xFF9090A8);
        y += 20;
        Draw.rounded(c, left, y, right - left - 74, 18, 4, 0xFF222232);
        String cursor = System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "";
        Draw.text(c, presetName + cursor, left + 6, y + 5, -1);
        button(c, right - 70, y, 70, "Сохранить", () ->
            status = Horek.CONFIGS.savePreset(presetName) ? "Сохранено" : "Не удалось: проверьте имя");
        y += 24;
        for (String name : Horek.CONFIGS.userPresets()) {
            button(c, left, y, right - left - 74, name, () -> {
                status = Horek.CONFIGS.loadPreset(name) ? "Загружен: " + name : "Ошибка загрузки";
            });
            button(c, right - 70, y, 70, "Удалить", () -> {
                status = Horek.CONFIGS.deletePreset(name) ? "Удалён: " + name : "Ошибка удаления";
            });
            y += 21;
        }
        Draw.text(c, status, left + 4, y + 4, Horek.accent(0));
        return y + 18;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        // с конца: элементы, нарисованные позже, лежат сверху
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.button == button && mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                if (h.drag) dragging = h;
                h.action.accept(mx, my);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return false;
        dragging.action.accept(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scrollTarget = Math.max(0, Math.min(scrollTarget - (float) vertical * 24,
            contentHeight - (viewBottom - viewTop)));
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        int ch = input.codepoint();
        if (tab == 4 && picking == null && presetName.length() < 24
            && (Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_')) {
            presetName += Character.toString(ch);
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (tab == 4 && key == GLFW.GLFW_KEY_BACKSPACE && !presetName.isEmpty()) {
            presetName = presetName.substring(0, presetName.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && picking != null) {
            picking = null;
            return true;
        }
        if (Horek.menuKey.matchesKey(input) && tab != 4) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        Horek.CONFIGS.save();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
