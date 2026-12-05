package dev.onex.misc;

import java.util.ArrayList;
import java.util.List;

public final class Notifications {
    public record Note(String text, long until) {}
    private final List<Note> notes = new ArrayList<>();

    public void push(String text, long now, long durationMs) {
        notes.add(new Note(text, now + durationMs));
        while (notes.size() > 5) notes.remove(0);
    }

    public List<Note> active(long now) {
        notes.removeIf(n -> n.until() <= now);
        return notes;
    }
}
