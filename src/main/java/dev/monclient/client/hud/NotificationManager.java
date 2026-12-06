package dev.monclient.client.hud;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Short-lived text notifications shown by the Notifications HUD module. */
public final class NotificationManager {
    private static final int MAX = 6;
    private static final long LIFETIME_MS = 3500;

    private record Entry(String text, long expiresAt) {}

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();

    private NotificationManager() {}

    public static synchronized void push(String text) {
        ENTRIES.addLast(new Entry(text, System.currentTimeMillis() + LIFETIME_MS));
        while (ENTRIES.size() > MAX) ENTRIES.removeFirst();
    }

    public static synchronized List<String> active() {
        long now = System.currentTimeMillis();
        ENTRIES.removeIf(e -> e.expiresAt() <= now);
        List<String> out = new ArrayList<>(ENTRIES.size());
        for (Entry e : ENTRIES) out.add(e.text());
        return out;
    }
}
