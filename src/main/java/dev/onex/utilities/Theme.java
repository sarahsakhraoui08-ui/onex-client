package dev.onex.utilities;

public final class Theme {
    public static final int BLACK = 0xFF080808, GRAY = 0xFF151515, HOVER = 0xFF202020,
            WHITE = 0xFFFFFFFF, ACCENT = 0xFFBDBDBD, MUTED = 0xFF7A7A7A, BORDER = 0xFF2C2C2C;
    private Theme() {}

    public static int alpha(int argb, double factor) {
        int a = (int) Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, factor)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = (a >>> shift) & 0xFF, y = (b >>> shift) & 0xFF;
            out |= ((int) Math.round(x + (y - x) * t) & 0xFF) << shift;
        }
        return out;
    }
}
