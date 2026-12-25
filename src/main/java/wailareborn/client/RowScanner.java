package wailareborn.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.Loader;
import wailareborn.Errors;
import wailareborn.compat.WailaScanner;

/** Searches all mods for rows that their blocks and mobs could show. Spread over many ticks. */
public final class RowScanner {

    private static final long NANOS_PER_TICK = 25_000_000;

    private final List<Runnable> jobs = new ArrayList<>();
    private final int before = count();
    private int done;

    public RowScanner() {
        jobs.add(LangLines::learnAll);
        if (isComplete() && Loader.isModLoaded("Waila")) jobs.addAll(WailaScanner.jobs());
    }

    /** Outside of a world only the language files can be searched. */
    public static boolean isComplete() {
        return Minecraft.getMinecraft().theWorld != null;
    }

    /** @return whether it is finished */
    public boolean run() {
        long end = System.nanoTime() + NANOS_PER_TICK;
        while (done < jobs.size() && System.nanoTime() < end) {
            try {
                jobs.get(done)
                    .run();
            } catch (Exception | LinkageError | StackOverflowError e) {
                // Some blocks cannot exist without a place in the world.
                Errors.report("search for rows", e);
            }
            done++;
        }
        return done >= jobs.size();
    }

    public float progress() {
        return (float) done / jobs.size();
    }

    private static int count() {
        int count = 0;
        for (Rows.Kind kind : Rows.Kind.values()) count += Rows.all(kind)
            .size();
        return count;
    }

    public int found() {
        return count() - before;
    }
}
