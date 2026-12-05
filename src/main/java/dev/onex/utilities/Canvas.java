package dev.onex.utilities;

/** Drawing surface. The Minecraft adapter implements it, so GUI and HUD code stay game independent. */
public interface Canvas {
    void fill(int x, int y, int w, int h, int argb);
    void text(String text, int x, int y, int argb);
    int textWidth(String text);
    void clip(int x, int y, int w, int h);
    void unclip();
    void push(float x, float y, float scale);
    void pop();
    void item(Object handle, int x, int y);
    void logo(int x, int y, int size);

    default void outline(int x, int y, int w, int h, int argb) {
        fill(x, y, w, 1, argb);
        fill(x, y + h - 1, w, 1, argb);
        fill(x, y + 1, 1, h - 2, argb);
        fill(x + w - 1, y + 1, 1, h - 2, argb);
    }

    default String trim(String s, int max) {
        if (textWidth(s) <= max) return s;
        while (!s.isEmpty() && textWidth(s + "..") > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
}
