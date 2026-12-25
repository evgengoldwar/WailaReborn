package wailareborn.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.IWailaTooltipRenderer;
import mcp.mobius.waila.api.SpecialChars;
import mcp.mobius.waila.api.impl.ModuleRegistrar;
import wailareborn.api.Element;
import wailareborn.api.Tooltip;
import wailareborn.client.LangLines;
import wailareborn.client.Rows;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.LineElement;

/** One line that a mod wrote for Waila, taken apart into its text, icons and bars. */
final class WailaLine {

    private static final int MAX_NAME = 60;

    /** Text without colours, icons and spaces at the ends. */
    final String plain;
    /** What there is besides text, or null. */
    final String kind;
    /** Identifies this kind of line in the settings. Null for an empty line. */
    final String id;

    private final String mod;
    private final String colored;
    private final Rows.Mode standard;
    private final LangLines.Line known;
    private final List<Element> elements = new ArrayList<>();

    /**
     * @param key      identifies the line within the tooltip, for the movement of bars
     * @param standard whether the line is shown until the player decides otherwise
     */
    WailaLine(String raw, String key, String mod, Rows.Mode standard, IWailaCommonAccessor accessor) {
        this.mod = mod;
        this.standard = standard;
        LineElement line = new LineElement();
        StringBuilder text = new StringBuilder();
        String kind = null;
        boolean inLine = false;
        int end = 0;
        Matcher matcher = SpecialChars.patternRender.matcher(raw);
        while (matcher.find()) {
            String before = clean(raw.substring(end, matcher.start()));
            line.text(before);
            text.append(before);
            end = matcher.end();

            String name = matcher.group("name");
            String[] args = matcher.group("args")
                .split(SpecialChars.WailaRendererComma);
            kind = name.startsWith("waila.") ? name.substring(6) : name;
            ItemStack stack = name.equals("waila.stack") ? stack(args) : null;
            if (stack != null) {
                line.icon(stack);
                inLine = true;
            } else if (name.equals("waila.bar") && args.length > 3) {
                // Arguments are the label, the upper and lower colour, and the progress.
                elements.add(
                    new BarElement(key, Float.parseFloat(args[3]), Integer.parseInt(args[1]), args[0]).withoutTrail());
                text.append(args[0]);
            } else if (name.equals("waila.rfenergy") && args.length > 1) {
                int amount = Integer.parseInt(args[0]), capacity = Integer.parseInt(args[1]);
                elements.add(
                    new BarElement(
                        key,
                        (float) amount / Math.max(1, capacity),
                        0xD13A30,
                        String.format(Locale.ROOT, "%,d / %,d RF", amount, capacity)).withoutTrail());
            } else {
                IWailaTooltipRenderer renderer = ModuleRegistrar.instance()
                    .getTooltipRenderer(name);
                if (renderer == null) continue;
                line.part(new WailaRendererElement(renderer, args, accessor));
                inLine = true;
            }
        }
        String rest = clean(raw.substring(end));
        line.text(rest);
        text.append(rest);

        colored = text.toString()
            .trim();
        plain = LangLines.plain(colored);
        this.kind = kind;
        // The label of a bar is on the bar already.
        if (inLine || elements.isEmpty() && !plain.isEmpty()) elements.add(line);

        if (plain.isEmpty() || isItem()) {
            known = null;
            id = kind == null ? null : mod + "|#" + kind;
        } else {
            known = LangLines.find(plain);
            id = known != null ? known.id : mod + "|" + name();
        }
    }

    /** An item with its amount, where the text is different for every item. */
    boolean isItem() {
        return "stack".equals(kind) && (plain.isEmpty() || Character.isDigit(plain.charAt(0)));
    }

    /** The part of the text that stays the same. */
    private String name() {
        int colon = plain.indexOf(':');
        String name = LangLines.withoutNumbers(colon > 0 ? plain.substring(0, colon) : plain)
            .trim();
        return name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name;
    }

    /** Adds the line to the list in the settings. */
    void learn(Rows.Kind kindOfTarget) {
        if (id == null) return;
        if (known != null) {
            known.learn(kindOfTarget, standard);
        } else if (plain.isEmpty() || isItem()) {
            String key = "wailareborn.line." + kind;
            String label = I18n.format(key);
            if (label.equals(key)) label = kind;
            Rows.learn(kindOfTarget, id, mod, label, label, standard);
        } else {
            Rows.learn(kindOfTarget, id, mod, plain.indexOf(':') > 0 ? name() + ": \u2026" : name(), colored, standard);
        }
    }

    void add(Tooltip tooltip) {
        learn(tooltip.getKind());
        tooltip.row(id);
        for (Element element : elements) tooltip.add(element);
    }

    /** Arguments are the registry, where 0 is blocks and 1 is items, then the name, the amount and the damage. */
    private static ItemStack stack(String[] args) {
        if (args.length < 4) return null;
        // Blocks have an item of the same name.
        Item item = (Item) Item.itemRegistry.getObject(args[1]);
        return item == null ? null : new ItemStack(item, 1, Integer.parseInt(args[3]));
    }

    private static String clean(String text) {
        text = text.replace(SpecialChars.TAB, "  ");
        text = SpecialChars.patternIcon.matcher(text)
            .replaceAll("");
        return SpecialChars.patternWaila.matcher(text)
            .replaceAll("");
    }
}
