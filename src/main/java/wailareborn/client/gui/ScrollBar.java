package wailareborn.client.gui;

import wailareborn.client.render.Draw;

/** Position of a list that is longer than its place on the screen, with a bar that can be dragged. */
final class ScrollBar {

    /** The bar itself is too thin to hit, so everything this close to the edge counts. */
    private static final int GRIP = 8;

    private int right, top, height, total;
    private int offset;
    private boolean held;
    /** Where the bar was grabbed, relative to its top. */
    private float grab;

    /**
     * @param right edge of the panel
     * @param total height of the whole list
     */
    void place(int right, int top, int height, int total) {
        this.right = right;
        this.top = top;
        this.height = height;
        this.total = total;
        by(0);
    }

    int offset() {
        return offset;
    }

    boolean isHeld() {
        return held;
    }

    void by(int amount) {
        offset = Math.max(0, Math.min(max(), offset + amount));
    }

    void release() {
        held = false;
    }

    private int max() {
        return Math.max(0, total - height);
    }

    private float barHeight() {
        return Math.max(16, (float) height * height / Math.max(1, total));
    }

    private float barTop() {
        return top + (height - barHeight()) * offset / Math.max(1, max());
    }

    boolean over(int mouseX, int mouseY) {
        return max() > 0 && mouseX >= right - GRIP && mouseX < right && mouseY >= top && mouseY < top + height;
    }

    /** Call after a click for which {@link #over} is true. */
    void grab(float mouseY) {
        held = true;
        boolean onBar = mouseY >= barTop() && mouseY < barTop() + barHeight();
        // A click beside the bar brings its middle to the mouse.
        grab = onBar ? mouseY - barTop() : barHeight() / 2;
        drag(mouseY);
    }

    void drag(float mouseY) {
        float free = height - barHeight();
        if (free <= 0) return;
        offset = Math.round((mouseY - grab - top) / free * max());
        by(0);
    }

    void draw(int mouseX, int mouseY) {
        if (max() <= 0) return;
        boolean active = held || over(mouseX, mouseY);
        Draw.rounded(right - 6, top, 4, height, 2, 0x30FFFFFF);
        Draw.rounded(right - 6, barTop(), 4, barHeight(), 2, active ? 0xFFFFFFFF : 0x90FFFFFF);
    }
}
