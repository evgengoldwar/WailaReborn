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
        return of(kind, part) + " / " + of(kind, whole);
    }

    public static String of(String kind, long value) {
        switch (BarStyle.get(kind).numbers) {
            case "dot":
                return separated(value, '.');
            case "space":
                return separated(value, ' ');
            case "plain":
                return Long.toString(value);
            case "short":
                return compact(value);
            case "scientific":
                return scientific(value);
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
    private static String scientific(long value) {
        if (value < 1000) return Long.toString(value);
        int power = 0;
        long unit = 1;
        while (value / unit >= 10) {
            unit *= 10;
            power++;
        }
        return hundredths(value / (unit / 100)) + "E" + power;
    }

    /** Short form such as 1.25M. Rounds down, so that only a full storage looks full. */
    public static String compact(long value) {
        if (value < 1000) return Long.toString(value);
        int power = 0;
        long unit = 1;
        while (power < SUFFIXES.length - 1 && value / unit >= 1000) {
            unit *= 1000;
            power++;
        }
        return hundredths(value / (unit / 100)) + SUFFIXES[power];
    }

    /** @return the number divided by 100, without zeros at the end */
    private static String hundredths(long value) {
        return String.format(Locale.ROOT, "%d.%02d", value / 100, value % 100)
            .replaceAll("\\.?0+$", "");
    }
}
