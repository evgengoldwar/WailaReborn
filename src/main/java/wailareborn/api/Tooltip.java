package wailareborn.api;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;

import wailareborn.client.Rows;
import wailareborn.client.element.BarElement;
import wailareborn.client.element.ItemsElement;
import wailareborn.client.element.TextElement;

/** Rows shown below the title. Rebuilt every client tick while something is looked at. */
public final class Tooltip {

    private final List<Element> elements = new ArrayList<>();
    /** Id of the row that each element belongs to. */
    private final List<String> ids = new ArrayList<>();
    private String row = "";
    private final Rows.Kind kind;

    public Tooltip(Rows.Kind kind) {
        this.kind = kind;
    }

    public Rows.Kind getKind() {
        return kind;
    }

    /**
     * Names what is added from now on. Players can hide each named row or move it behind the details key.
     *
     * @param id has to stay the same between updates of a mod, since the settings are saved with it
     */
    public Tooltip row(String id) {
        row = id;
        return this;
    }

    public Tooltip add(Element element) {
        elements.add(element);
        ids.add(row);
        return this;
    }

    public Tooltip text(String text) {
        return add(new TextElement(text, null, 0));
    }

    /** "Label: value" with the value highlighted. */
    public Tooltip property(String label, String value) {
        return add(new TextElement(label + ": ", value, 0));
    }

    /** Same as {@link #property(String, String)} with a custom RGB colour for the value. */
    public Tooltip property(String label, String value, int rgb) {
        return add(new TextElement(label + ": ", value, rgb));
    }

    /**
     * @param key      identifies the bar between rebuilds, so that its movement can be animated
     * @param progress 0..1
     * @param rgb      bar colour
     * @param label    text on the bar, may be null
     */
    public Tooltip bar(String key, float progress, int rgb, String label) {
        return add(new BarElement(key, progress, rgb, label));
    }

    public Tooltip items(List<ItemStack> stacks) {
        return stacks.isEmpty() ? this : add(new ItemsElement(stacks));
    }

    /** What to draw now. Depends on the settings and on whether the details key is held. */
    public List<Element> getElements() {
        return Rows.visible(kind, elements, ids);
    }

    /** Ids of all rows, also of those that are hidden. */
    public Set<String> getRows() {
        return new LinkedHashSet<>(ids);
    }
}
