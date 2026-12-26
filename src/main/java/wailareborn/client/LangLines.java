package wailareborn.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.util.StringTranslate;

/**
 * Lines for Waila found in the language files of all mods. With these a line is known before it was ever seen, and it
 * can be recognised no matter which numbers or names are in it.
 */
public final class LangLines {

    public static final class Line {

        public final String id;
        private final String mod, label, sample;
        private final Pattern pattern;
        /** How many letters are the same in every such line. */
        private final int letters;

        private Line(String key, String mod, String text) {
            id = "lang:" + key;
            this.mod = mod;
            // Indented lines are compared without the spaces, too.
            text = text.trim();
            StringBuilder regex = new StringBuilder(), sample = new StringBuilder(), label = new StringBuilder();
            int end = 0, letters = 0;
            Matcher matcher = PLACEHOLDER.matcher(text);
            while (matcher.find()) {
                boolean percent = matcher.group()
                    .equals("%%");
                String fixed = text.substring(end, matcher.start()) + (percent ? "%" : "");
                letters += literal(fixed, regex);
                sample.append(fixed);
                label.append(fixed);
                if (!percent) {
                    regex.append(".*?");
                    sample.append("12");
                    label.append('\u2026');
                }
                end = matcher.end();
            }
            String rest = text.substring(end);
            this.letters = letters + literal(rest, regex);
            this.sample = sample.append(rest)
                .toString()
                .trim();
            this.label = plain(
                label.append(rest)
                    .toString());
            pattern = Pattern.compile("\\s*" + regex + "\\s*");
        }

        private static int literal(String text, StringBuilder regex) {
            // Not trimmed, spaces around a placeholder count.
            text = withoutNumbers(EnumChatFormatting.getTextWithoutFormattingCodes(text));
            regex.append(Pattern.quote(text));
            int letters = 0;
            for (int i = 0; i < text.length(); i++) if (Character.isLetter(text.charAt(i))) letters++;
            return letters;
        }

        public void learn(Rows.Kind kind, Rows.Mode standard) {
            Rows.learn(kind, id, mod, label, sample, standard);
        }
    }

    private static final Pattern PLACEHOLDER = Pattern.compile("%%|%(?:\\d+\\$)?[-#+0,(]*\\d*(?:\\.\\d+)?[a-zA-Z]");
    private static final Pattern NUMBER = Pattern.compile("\\d+");
    /** Keys with one of these belong to settings and not to the tooltip. */
    private static final String[] OTHER_KEYS = { "config", "option", "keybind", ".gui.", "key.", "category" };
    /** With fewer letters nearly every line would match. */
    private static final int MIN_LETTERS = 3;
    private static final int CACHE_SIZE = 1000;

    private static List<Line> lines;
    private static String language;
    /** Values are null for texts that match nothing. */
    private static final Map<String, Line> CACHE = new LinkedHashMap<String, Line>(16, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Line> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    private LangLines() {}

    /** Adds all lines to the list in the settings. */
    static void learnAll() {
        load();
        for (Line line : lines) line.learn(Rows.Kind.BLOCK, Rows.Mode.SHOW);
    }

    /** @return the line that the text was made from, or null */
    public static Line find(String plain) {
        load();
        String text = withoutNumbers(plain);
        if (CACHE.containsKey(text)) return CACHE.get(text);
        Line best = null;
        for (Line line : lines) {
            if ((best == null || line.letters > best.letters) && line.pattern.matcher(text)
                .matches()) best = line;
        }
        CACHE.put(text, best);
        return best;
    }

    public static String plain(String text) {
        return EnumChatFormatting.getTextWithoutFormattingCodes(text)
            .trim();
    }

    public static String withoutNumbers(String text) {
        return NUMBER.matcher(text)
            .replaceAll("#");
    }

    private static void load() {
        Minecraft mc = Minecraft.getMinecraft();
        String current = mc.getLanguageManager()
            .getCurrentLanguage()
            .getLanguageCode();
        if (lines != null && current.equals(language)) return;
        language = current;
        lines = new ArrayList<>();
        CACHE.clear();

        IResourceManager resources = mc.getResourceManager();
        Set<String> keys = new HashSet<>();
        for (Object o : resources.getResourceDomains()) {
            String domain = (String) o;
            // Single words and the names of its settings.
            if (domain.equals("waila") || domain.equals("wailareborn")) continue;
            String mod = Rows.modOfDomain(domain);
            for (String file : new String[] { "en_US", current }) {
                for (String key : keys(resources, new ResourceLocation(domain, "lang/" + file + ".lang"))) {
                    if (!isLine(key) || !keys.add(key)) continue;
                    String text = StatCollector.translateToLocal(key);
                    if (text.equals(key)) continue;
                    Line line = new Line(key, mod, text);
                    if (line.letters >= MIN_LETTERS) lines.add(line);
                }
            }
        }
    }

    private static Set<String> keys(IResourceManager resources, ResourceLocation file) {
        Set<String> keys = new HashSet<>();
        try {
            for (Object o : resources.getAllResources(file)) {
                keys.addAll(
                    StringTranslate.parseLangFile(((IResource) o).getInputStream())
                        .keySet());
            }
        } catch (IOException e) {
            // Most mods are not translated into every language.
        }
        return keys;
    }

    private static boolean isLine(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        if (!lower.contains("waila")) return false;
        for (String other : OTHER_KEYS) if (lower.contains(other)) return false;
        return true;
    }
}
