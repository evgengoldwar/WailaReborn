package wailareborn.compat;

import java.awt.Dimension;

import mcp.mobius.waila.api.IWailaCommonAccessor;
import mcp.mobius.waila.api.IWailaTooltipRenderer;
import mcp.mobius.waila.api.IWailaVariableWidthTooltipRenderer;
import wailareborn.api.Element;
import wailareborn.client.render.Items;

/** Part of a line that another mod draws itself, such as an aspect of Thaumcraft. */
final class WailaRendererElement extends Element {

    /** For renderers that would fill the whole tooltip of Waila. */
    private static final int WIDTH = 110;

    private final IWailaTooltipRenderer renderer;
    private final String[] args;
    private final IWailaCommonAccessor accessor;
    private final Dimension size;

    WailaRendererElement(IWailaTooltipRenderer renderer, String[] args, IWailaCommonAccessor accessor) {
        this.renderer = renderer;
        this.args = args;
        this.accessor = accessor;
        setWidth();
        size = renderer.getSize(args, accessor);
    }

    private void setWidth() {
        if (renderer instanceof IWailaVariableWidthTooltipRenderer) {
            ((IWailaVariableWidthTooltipRenderer) renderer).setMaxLineWidth(WIDTH);
        }
    }

    @Override
    public int getWidth() {
        return size.width;
    }

    @Override
    public int getHeight() {
        return size.height + 2;
    }

    @Override
    public void draw(int x, int y, int width, float alpha) {
        // These do not know about transparency, so they disappear halfway through the fade.
        if (alpha <= 0.5f) return;
        setWidth();
        Items.guarded("renderer " + renderer.getClass(), x, y + 1, () -> renderer.draw(args, accessor));
    }
}
