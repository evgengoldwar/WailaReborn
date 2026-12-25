package wailareborn.client;

import java.util.HashMap;
import java.util.Map;

import wailareborn.Config;

/** Values that glide towards their target instead of jumping. Advanced once per frame. */
public final class Animation {

    private static final Map<String, Float> VALUES = new HashMap<>();
    private static long lastFrame = System.nanoTime();
    private static float delta;

    private Animation() {}

    public static void nextFrame() {
        long now = System.nanoTime();
        delta = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
    }

    /** Forgets everything, so that values of a new target start where they are. */
    public static void clear() {
        VALUES.clear();
    }

    /** Seconds since the last frame. */
    public static float delta() {
        return delta;
    }

    /** @param speed roughly how many times per second the distance shrinks by two thirds */
    public static float approach(float current, float target, float speed) {
        if (!Config.animations || Math.abs(target - current) < 0.0005f) return target;
        return target + (current - target) * (float) Math.exp(-speed * delta);
    }

    public static float smooth(String key, float target, float speed) {
        Float current = VALUES.get(key);
        float next = current == null ? target : approach(current, target, speed);
        VALUES.put(key, next);
        return next;
    }
}
