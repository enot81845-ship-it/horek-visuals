package dev.horek.core;

import dev.horek.core.Module.Category;
import dev.horek.core.Setting.Bool;
import dev.horek.core.Setting.Color;
import dev.horek.core.Setting.Mode;
import dev.horek.core.Setting.Num;

import java.util.ArrayList;
import java.util.List;

/** Единственное место, где объявляются все модули и настройки. */
public final class Catalog {
    public final List<Module> modules = new ArrayList<>();

    private Module add(String id, String name, String desc, Category c, boolean on) {
        Module m = new Module(id, name, desc, c, on);
        modules.add(m);
        return m;
    }

    public Module get(String id) {
        for (Module m : modules) {
            if (m.id.equals(id)) return m;
        }
        throw new IllegalArgumentException("Нет модуля " + id);
    }

    private static Color color(int argb) { return new Color("color", "Цвет", argb); }

    public Catalog() {
        add("theme", "Тема", "Цвета меню и HUD, скорость анимаций", Category.THEME, true)
            .add(new Color("accent", "Акцент", 0xFF8B7CFF))
            .add(new Color("accent2", "Второй цвет", 0xFF4FD8E8))
            .add(new Color("panel", "Фон панелей", 0xD0141420))
            .add(new Num("animSpeed", "Скорость анимаций", 1.0, 0.25, 3.0, 0.05))
            .add(new Num("rounding", "Скругление", 5, 0, 8, 1));

        add("hitParticles", "Частицы удара", "Искры, звёзды или кольца при атаке", Category.WORLD, true)
            .add(color(0xFFFFC85A))
            .add(new Color("critColor", "Цвет крита", 0xFFFF4D6D))
            .add(new Mode("shape", "Форма", "Искры", "Звёзды", "Кольца"))
            .add(new Num("count", "Количество", 18, 4, 60, 1))
            .add(new Num("size", "Размер", 0.09, 0.03, 0.25, 0.01))
            .add(new Num("life", "Время жизни, с", 0.8, 0.2, 2.0, 0.1))
            .add(new Bool("glow", "Свечение", true));

        add("jumpCircles", "Круги прыжка", "Расходящееся кольцо под ногами", Category.WORLD, true)
            .add(color(0xFF8B7CFF))
            .add(new Num("radius", "Радиус", 1.2, 0.4, 3.0, 0.1))
            .add(new Num("width", "Толщина", 0.2, 0.05, 0.6, 0.05))
            .add(new Num("life", "Длительность, с", 0.9, 0.3, 2.5, 0.1));

        add("trail", "След", "Светящаяся лента за игроком", Category.WORLD, false)
            .add(color(0xB04FD8E8))
            .add(new Num("length", "Длина, тиков", 16, 4, 60, 1))
            .add(new Num("height", "Высота", 0.5, 0.05, 1.8, 0.05))
            .add(new Bool("firstPerson", "Виден от 1-го лица", false));

        add("targetMarker", "Маркер цели", "Кольцо вокруг атакованной цели (не сквозь стены)", Category.WORLD, true)
            .add(color(0xFFFF6B8A))
            .add(new Num("speed", "Скорость", 1.0, 0.2, 3.0, 0.1))
            .add(new Num("holdTime", "Удержание, с", 3, 1, 10, 0.5));

        add("chinaHat", "Шляпа", "Коническая шляпа над своим игроком (вид от 3-го лица)", Category.WORLD, false)
            .add(color(0x908B7CFF))
            .add(new Num("radius", "Радиус", 0.55, 0.3, 1.0, 0.05))
            .add(new Num("height", "Высота", 0.28, 0.1, 0.6, 0.02));

        add("killEffect", "Эффект убийства", "Взрыв частиц и кольцо при гибели цели", Category.WORLD, true)
            .add(color(0xFFB388FF))
            .add(new Num("intensity", "Интенсивность", 1.0, 0.3, 3.0, 0.1))
            .add(new Bool("sound", "Звук", true));

        add("damageNumbers", "Числа урона", "Всплывающий урон по атакованной цели", Category.WORLD, true)
            .add(color(0xFFFFE08A))
            .add(new Num("scale", "Размер", 1.0, 0.5, 2.5, 0.1));

        add("crosshair", "Прицел", "Свой прицел вместо стандартного", Category.SCREEN, false)
            .add(color(0xFFFFFFFF))
            .add(new Mode("style", "Стиль", "Крест", "Точка", "Круг"))
            .add(new Num("length", "Длина", 4, 1, 12, 1))
            .add(new Num("gap", "Отступ", 2, 0, 10, 1))
            .add(new Num("thickness", "Толщина", 1, 1, 4, 1))
            .add(new Bool("dynamic", "Реакция на перезарядку атаки", true));

        add("zoom", "Зум", "Плавное приближение по клавише V", Category.SCREEN, true)
            .add(new Num("factor", "Кратность", 3.0, 1.5, 8.0, 0.5))
            .add(new Num("smooth", "Плавность", 10, 2, 30, 1));

        add("timeChanger", "Время суток", "Меняет только картинку на клиенте", Category.SCREEN, false)
            .add(new Num("time", "Время, тики", 18000, 0, 23999, 100));

        add("vignette", "Виньетка и тон", "Цветная виньетка и лёгкая тонировка экрана", Category.SCREEN, false)
            .add(color(0x90140A2E))
            .add(new Num("size", "Ширина", 0.18, 0.05, 0.4, 0.01))
            .add(new Color("tint", "Тонировка", 0x10FF9A5A))
            .add(new Bool("lowHealth", "Пульс при низком здоровье", true));

        add("newYear", "Новый год", "Снег, гирлянда и отсчёт в меню", Category.SCREEN, true)
            .add(new Num("flakes", "Снежинки", 80, 0, 200, 10));
        add("gps", "GPS", "Метки: /horek add, go, list, del, off", Category.HUD, true)
            .add(new Bool("auto", "Вести сразу, без клика", false))
            .position(0.5, 0.04);
        add("events", "Ивенты", "Расписание из config/horek/events.txt", Category.HUD, true)
            .add(new Bool("notify", "Уведомления", true))
            .add(new Num("warn", "Предупредить за, мин", 5, 1, 30, 1))
            .add(new Num("count", "Сколько показывать", 2, 1, 5, 1))
            .position(0.99, 0.05);
        add("hitSound", "Звук удара", "Свой звук при атаке", Category.SCREEN, false)
            .add(new Mode("type", "Звук", "Опыт", "Стрела"))
            .add(new Num("volume", "Громкость", 0.6, 0.1, 1.0, 0.1))
            .add(new Num("pitch", "Тон", 1.0, 0.5, 2.0, 0.1));
        add("worldParticles", "Частицы мира", "Снег, огоньки или лепестки вокруг", Category.WORLD, false)
            .add(new Mode("type", "Вид", "Снег", "Огоньки", "Лепестки"))
            .add(new Num("count", "За тик", 3, 1, 15, 1));
        add("nimbus", "Нимб", "Кольцо частиц над головой (от 3-го лица)", Category.WORLD, false);
        add("stats", "Мир и игрок", "Скорость, биом, измерение, время игры, тотемы", Category.HUD, false)
            .add(new Bool("speed", "Скорость", true))
            .add(new Bool("biome", "Биом", true))
            .add(new Bool("dimension", "Измерение", true))
            .add(new Bool("session", "Время игры", true))
            .add(new Bool("totems", "Тотемы", true))
            .position(0.01, 0.3);
        add("cooldowns", "Кулдауны", "Перезарядка предметов", Category.HUD, true)
            .position(0.5, 0.7);
        add("mascot", "Маскот", "Хорёк у ника (свой и друзей) и в меню", Category.SCREEN, true);
        add("lowFire", "Низкий огонь", "Огонь меньше закрывает обзор", Category.SCREEN, true)
            .add(new Num("height", "Опустить", 0.3, 0.0, 0.6, 0.05));
        add("lowHands", "Низкие руки", "Щит и предметы ниже", Category.SCREEN, false)
            .add(new Num("height", "Опустить", 0.15, 0.0, 0.5, 0.05));
        add("noHurtCam", "Без тряски", "Камера не дёргается при уроне", Category.SCREEN, false);
        add("watermark", "Водяной знак", "Название мода в углу", Category.HUD, true)
            .position(0.01, 0.01);
        add("info", "Инфо-панель", "FPS, пинг, координаты, направление", Category.HUD, true)
            .add(new Bool("fps", "FPS", true))
            .add(new Bool("ping", "Пинг", true))
            .add(new Bool("coords", "Координаты", true))
            .position(0.01, 0.09);
        add("armorHud", "Броня", "Предметы брони и прочность", Category.HUD, true)
            .position(0.62, 0.86);
        add("potionHud", "Эффекты зелий", "Список эффектов с таймерами", Category.HUD, true)
            .position(0.99, 0.25);
        add("targetHud", "Target HUD", "Имя, здоровье, броня и дистанция цели", Category.HUD, true)
            .add(new Num("scale", "Масштаб", 1.0, 0.6, 1.8, 0.1))
            .position(0.62, 0.58);
        add("keystrokes", "Клавиши и CPS", "WASD, пробел, кнопки мыши", Category.HUD, false)
            .add(new Bool("cps", "Показывать CPS", true))
            .position(0.01, 0.65);
    }
}
