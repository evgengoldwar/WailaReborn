package wailareborn;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Logs each source of errors once, since most of our code runs every tick or frame. */
public final class Errors {

    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private Errors() {}

    public static void report(String source, Throwable error) {
        if (REPORTED.add(source)) {
            WailaReborn.LOG.warn("Error in {}, further errors from it will not be logged", source, error);
        }
    }
}
