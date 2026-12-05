package dev.onex.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public abstract class Setting {
    public final String id, name;

    protected Setting(String id, String name) { this.id = id; this.name = name; }

    public abstract String display();
    /** direction is +1 (left click) or -1 (right click). */
    public abstract void step(int direction);
    public abstract void reset();
    public abstract JsonElement write();
    public abstract void read(JsonElement json);

    public static final class Bool extends Setting {
        private final boolean initial;
        public boolean value;
        public Bool(String id, String name, boolean initial) { super(id, name); this.initial = value = initial; }
        @Override public String display() { return value ? "On" : "Off"; }
        @Override public void step(int d) { value = !value; }
        @Override public void reset() { value = initial; }
        @Override public JsonElement write() { return new JsonPrimitive(value); }
        @Override public void read(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isBoolean()) value = j.getAsBoolean();
        }
    }

    public static final class Number extends Setting {
        public final double min, max, step;
        private final double initial;
        public double value;
        public Number(String id, String name, double initial, double min, double max, double step) {
            super(id, name);
            this.min = min; this.max = max; this.step = step;
            this.initial = value = initial;
        }
        public void set(double v) {
            if (Double.isNaN(v)) return;
            double snapped = Math.round(v / step) * step;
            value = Math.max(min, Math.min(max, Math.round(snapped * 1000) / 1000.0));
        }
        public int asInt() { return (int) Math.round(value); }
        @Override public String display() { return step >= 1 ? Integer.toString(asInt()) : String.format(java.util.Locale.ROOT, "%.2f", value); }
        @Override public void step(int d) { set(value + d * step); }
        @Override public void reset() { value = initial; }
        @Override public JsonElement write() { return new JsonPrimitive(value); }
        @Override public void read(JsonElement j) {
            if (j.isJsonPrimitive() && j.getAsJsonPrimitive().isNumber()) set(j.getAsDouble());
        }
    }

    public static final class Mode extends Setting {
        public final String[] options;
        private final int initial;
        public int index;
        public Mode(String id, String name, String... options) { super(id, name); this.options = options; this.initial = 0; }
        public String value() { return options[index]; }
        @Override public String display() { return options[index]; }
        @Override public void step(int d) { index = Math.floorMod(index + d, options.length); }
        @Override public void reset() { index = initial; }
        @Override public JsonElement write() { return new JsonPrimitive(value()); }
        @Override public void read(JsonElement j) {
            if (!j.isJsonPrimitive()) return;
            for (int i = 0; i < options.length; i++) if (options[i].equals(j.getAsString())) index = i;
        }
    }

    public static final class Color extends Setting {
        public static final int[] PALETTE = {0xBDBDBD, 0xFFFFFF, 0x7A7A7A, 0xE05555, 0x55C87A, 0x5599E0, 0xE0B855, 0xA06BE0};
        public static final String[] NAMES = {"Light Gray", "White", "Gray", "Red", "Green", "Blue", "Gold", "Violet"};
        private final int initial;
        public int index;
        public Color(String id, String name, int initial) { super(id, name); this.initial = index = initial; }
        public int argb() { return 0xFF000000 | PALETTE[index]; }
        @Override public String display() { return NAMES[index]; }
        @Override public void step(int d) { index = Math.floorMod(index + d, PALETTE.length); }
        @Override public void reset() { index = initial; }
        @Override public JsonElement write() { return new JsonPrimitive(NAMES[index]); }
        @Override public void read(JsonElement j) {
            if (!j.isJsonPrimitive()) return;
            for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(j.getAsString())) index = i;
        }
    }
}
