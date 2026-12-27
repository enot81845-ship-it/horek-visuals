package dev.horek.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/** Базовый тип настройки. Ошибочные значения в JSON игнорируются. */
public abstract class Setting {
    public final String id;
    public final String name;
    public boolean hidden;

    protected Setting(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public abstract JsonElement save();
    public abstract void load(JsonElement json);
    public abstract void reset();

    public static final class Bool extends Setting {
        private final boolean def;
        public boolean value;

        public Bool(String id, String name, boolean def) {
            super(id, name);
            this.def = def;
            this.value = def;
        }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isBoolean()) value = j.getAsBoolean();
        }
        @Override public void reset() { value = def; }
    }

    public static final class Num extends Setting {
        public final double min, max, step;
        private final double def;
        private double value;

        public Num(String id, String name, double def, double min, double max, double step) {
            super(id, name);
            this.min = min;
            this.max = max;
            this.step = step;
            this.def = def;
            set(def);
        }
        public double get() { return value; }
        public float f() { return (float) value; }
        public int i() { return (int) Math.round(value); }
        public void set(double v) {
            if (Double.isNaN(v)) return;
            double snapped = step > 0 ? min + Math.round((v - min) / step) * step : v;
            value = Math.max(min, Math.min(max, snapped));
        }
        public double fraction() { return (value - min) / (max - min); }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isNumber()) set(j.getAsDouble());
        }
        @Override public void reset() { set(def); }
    }

    public static final class Color extends Setting {
        private final int def;
        public int argb;
        public boolean rainbow;

        public Color(String id, String name, int def) {
            super(id, name);
            this.def = def;
            this.argb = def;
        }
        /** Итоговый цвет с учётом режима радуги. */
        public int get(long timeMs, float offset) {
            return rainbow ? ColorUtil.rainbow(timeMs, offset, argb >>> 24) : argb;
        }
        @Override public JsonElement save() {
            JsonObject o = new JsonObject();
            o.addProperty("argb", String.format("%08X", argb));
            o.addProperty("rainbow", rainbow);
            return o;
        }
        @Override public void load(JsonElement j) {
            if (!j.isJsonObject()) return;
            JsonObject o = j.getAsJsonObject();
            try {
                if (o.has("argb")) argb = Integer.parseUnsignedInt(o.get("argb").getAsString(), 16);
                if (o.has("rainbow")) rainbow = o.get("rainbow").getAsBoolean();
            } catch (RuntimeException ignored) {
                // повреждённое значение: остаётся прежнее
            }
        }
        @Override public void reset() { argb = def; rainbow = false; }
    }

    public static final class Mode extends Setting {
        public final String[] options;
        private int index;

        public Mode(String id, String name, String... options) {
            super(id, name);
            this.options = options;
        }
        public int index() { return index; }
        public String get() { return options[index]; }
        public void cycle(int dir) { index = Math.floorMod(index + dir, options.length); }
        @Override public JsonElement save() { return new JsonPrimitive(get()); }
        @Override public void load(JsonElement j) {
            if (!j.isJsonPrimitive()) return;
            for (int k = 0; k < options.length; k++) {
                if (options[k].equals(j.getAsString())) index = k;
            }
        }
        @Override public void reset() { index = 0; }
    }
}
