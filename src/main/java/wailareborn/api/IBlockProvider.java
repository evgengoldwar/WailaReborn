package wailareborn.api;

/** Client side: adds rows to the tooltip of a block. */
public interface IBlockProvider {

    void append(BlockContext context, Tooltip tooltip);
}
