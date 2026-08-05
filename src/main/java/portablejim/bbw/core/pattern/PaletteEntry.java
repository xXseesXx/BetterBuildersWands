package portablejim.bbw.core.pattern;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/**
 * Represents one entry in a pattern palette. Can be a placeable block or a gap (traversed but not placed).
 */
public class PaletteEntry {

    public final Block block;
    public final int meta;
    public final float weight;
    public final boolean isGap;

    /**
     * Special sentinel entry representing a gap. Gaps are traversed during flood-fill but never placed.
     */
    public static final PaletteEntry GAP = new PaletteEntry(Blocks.air, 0, 0.0f, true);

    public PaletteEntry(Block block, int meta, float weight) {
        this(block, meta, weight, false);
    }

    private PaletteEntry(Block block, int meta, float weight, boolean isGap) {
        this.block = block;
        this.meta = meta;
        this.weight = weight;
        this.isGap = isGap;
    }

    /**
     * Create a gap entry.
     */
    public static PaletteEntry gap() {
        return GAP;
    }

    /**
     * Get the BlockKey for this entry (if not a gap).
     */
    public BlockKey toBlockKey() {
        if (isGap) {
            return null;
        }
        return new BlockKey(block, meta);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        PaletteEntry that = (PaletteEntry) o;
        if (isGap != that.isGap) return false;
        if (isGap) return true; // All gaps are equal
        return meta == that.meta && Float.compare(that.weight, weight) == 0 && block.equals(that.block);
    }

    @Override
    public int hashCode() {
        if (isGap) return 0;
        int result = block.hashCode();
        result = 31 * result + meta;
        result = 31 * result + (weight != +0.0f ? Float.floatToIntBits(weight) : 0);
        return result;
    }

    @Override
    public String toString() {
        if (isGap) {
            return "PaletteEntry{GAP}";
        }
        return String
                .format("PaletteEntry{%s:%d, weight=%.2f}", Block.blockRegistry.getNameForObject(block), meta, weight);
    }
}
