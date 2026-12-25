package wailareborn.api;

/** One row of the tooltip. Only ever used on the client. */
public abstract class Element {

    public abstract int getWidth();

    public abstract int getHeight();

    /**
     * @param width width available to the row, at least {@link #getWidth()}
     * @param alpha opacity of the whole tooltip, 0..1
     */
    public abstract void draw(int x, int y, int width, float alpha);
}
