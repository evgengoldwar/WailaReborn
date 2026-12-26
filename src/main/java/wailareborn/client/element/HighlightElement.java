package wailareborn.client.element;

import wailareborn.api.Element;
import wailareborn.client.render.Draw;

/** Marks a row in the preview of the settings. */
public class HighlightElement extends Element {

    private final Element row;
    private final boolean hidden;

    /** @param hidden the row is not shown in the game, so it is drawn paler */
    public HighlightElement(Element row, boolean hidden) {
        this.row = row;
        this.hidden = hidden;
    }

    @Override
    public void fitWidth(int availableWidth) {
        row.fitWidth(availableWidth);
    }

    @Override
    public int getWidth() {
        return row.getWidth();
    }

    @Override
    public int getHeight() {
        return row.getHeight();
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        Draw.rounded(x - 3, y, width + 6, getHeight(), 3, Draw.fade(hidden ? 0x50FF5F5F : 0x707D9BFF, alpha));
        // Icons disappear below half the opacity.
        row.draw(x, y, width, hidden ? alpha * 0.55f : alpha);
    }
}
