package wailareborn.api;

/** One row of the tooltip. Only ever used on the client. */
public abstract class Element {

    /**
     * Called before measuring the tooltip. Rows such as an inventory can wrap to this many GUI pixels.
     * A wider row is still allowed, in which case the whole tooltip will be scaled down to fit.
     */
    public void fitWidth(int availableWidth) {}

    public abstract int getWidth();

    public abstract int getHeight();

    /**
     * @param width width available to the row, at least {@link #getWidth()}
     * @param alpha opacity of the whole tooltip, 0..1
     */
    public abstract void draw(int x, int y, int width, float alpha);
}
