package portablejim.bbw.core.pattern;

import net.minecraft.block.Block;

/**
 * Immutable value type representing a (Block, metadata) pair. Used for palette membership checks and pattern matching.
 */
public class BlockKey {

    public final Block block;
    public final int meta;

    public BlockKey(Block block, int meta) {
        this.block = block;
        this.meta = meta;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        BlockKey blockKey = (BlockKey) o;
        return meta == blockKey.meta && block.equals(blockKey.block);
    }

    @Override
    public int hashCode() {
        int result = block.hashCode();
        result = 31 * result + meta;
        return result;
    }

    @Override
    public String toString() {
        return String.format("BlockKey{%s:%d}", Block.blockRegistry.getNameForObject(block), meta);
    }
}
