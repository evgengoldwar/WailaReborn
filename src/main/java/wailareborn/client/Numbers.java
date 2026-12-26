package wailareborn.client;

import java.util.Locale;

import wailareborn.BarStyle;

/** Ways to write large numbers. */
public final class Numbers {

    private static final String[] SUFFIXES = { "", "k", "M", "G", "T", "P", "E" };

    private Numbers() {}

    /**
     * "Part / whole" as the player chose it for this kind of bar.
     *
     * @param kind one of {@link BarStyle#kinds()}
     */
    public static String of(String kind, long part, long whole) {
        return of(kind, part) + " / " + whole(kind, whole);
    }

    /** For values that change. They keep zeros at the end, or the text would jump back and forth all the time. */
    public static String of(String kind, long value) {
        return of(kind, value, true);
    }

    /** For values that stay the same, such as the size of a tank. */
    public static String whole(String kind, long value) {
        return of(kind, value, false);
    }

    private static String of(String kind, long value, boolean zeros) {
        switch (BarStyle.get(kind).numbers) {
            case "dot":
                return separated(value, '.');
            case "space":
                return separated(value, ' ');
            case "plain":
                return Long.toString(value);
            case "short":
                return compact(value, zeros);
            case "scientific":
                return scientific(value, zeros);
            case "hex":
                return "0x" + Long.toHexString(value)
                    .toUpperCase(Locale.ROOT);
            default:
                return separated(value, ',');
        }
    }

    private static String separated(long value, char separator) {
        return String.format(Locale.ROOT, "%,d", value)
            .replace(',', separator);
    }

    /** Such as 5.24E5. Small numbers stay as they are. */
    private static String scientific(long value, boolean zeros) {
        if (value < 1000) return Long.toString(value);
        int power = 0;
        long unit = 1;
        while (value / unit >= 10) {
            unit *= 10;
            power++;
        }
        return hundredths(value / (unit / 100), zeros) + "E" + power;
    }

    /** Short form such as 1.25M. Rounds down, so that only a full storage looks full. */
    public static String compact(long value) {
        return compact(value, false);
    }

    private static String compact(long value, boolean zeros) {
        if (value < 1000) return Long.toString(value);
        int power = 0;
        long unit = 1;
        while (power < SUFFIXES.length - 1 && value / unit >= 1000) {
            unit *= 1000;
            power++;
        }
        return hundredths(value / (unit / 100), zeros) + SUFFIXES[power];
    }

    /** @return the number divided by 100 */
    private static String hundredths(long value, boolean zeros) {
        String text = String.format(Locale.ROOT, "%d.%02d", value / 100, value % 100);
        return zeros ? text : text.replaceAll("\\.?0+$", "");
    }
}
