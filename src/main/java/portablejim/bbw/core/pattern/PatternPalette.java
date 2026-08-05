package portablejim.bbw.core.pattern;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

/**
 * A palette of blocks used by a pattern. Provides methods for flood-fill matching and pattern sampling.
 */
public class PatternPalette {

    private final PaletteEntry[] entries;
    private final Set<BlockKey> matchSet;
    private final float[] cumulativeThresholds;

    public PatternPalette(PaletteEntry[] entries) {
        this.entries = entries;
        this.matchSet = buildMatchSet(entries);
        this.cumulativeThresholds = buildCumulativeThresholds(entries);
    }

    /**
     * Build the match set for flood-fill from all non-gap entries.
     */
    private static Set<BlockKey> buildMatchSet(PaletteEntry[] entries) {
        Set<BlockKey> set = new HashSet<>();
        for (PaletteEntry entry : entries) {
            if (!entry.isGap) {
                set.add(entry.toBlockKey());
            }
        }
        return set;
    }

    /**
     * Build the cumulative thresholds for weighted random selection. Used by noise patterns.
     */
    private static float[] buildCumulativeThresholds(PaletteEntry[] entries) {
        float[] thresholds = new float[entries.length];
        float sum = 0.0f;

        // First pass: compute total weight
        for (PaletteEntry entry : entries) {
            if (!entry.isGap) {
                sum += entry.weight;
            }
        }

        // Handle empty or all-gap palette
        if (sum <= 0.0f) {
            for (int i = 0; i < entries.length; i++) {
                thresholds[i] = (float) (i + 1) / entries.length;
            }
            return thresholds;
        }

        // Second pass: normalize and accumulate
        float cumulative = 0.0f;
        for (int i = 0; i < entries.length; i++) {
            if (!entries[i].isGap) {
                cumulative += entries[i].weight / sum;
            }
            thresholds[i] = cumulative;
        }

        // Ensure last threshold is exactly 1.0 to avoid floating point issues
        if (thresholds.length > 0) {
            thresholds[thresholds.length - 1] = 1.0f;
        }

        return thresholds;
    }

    /**
     * Create a palette from an inventory of blocks. Each non-empty slot gets equal weight. Empty slots are treated as
     * gaps.
     */
    public static PatternPalette fromInventory(IInventory inventory) {
        int size = inventory.getSizeInventory();
        PaletteEntry[] entries = new PaletteEntry[size];

        int nonEmptyCount = 0;
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null) {
                Block block = Block.getBlockFromItem(stack.getItem());
                if (block != null && block != Blocks.air) {
                    nonEmptyCount++;
                }
            }
        }

        // Calculate equal weight for each non-empty slot
        float equalWeight = nonEmptyCount > 0 ? 1.0f / nonEmptyCount : 1.0f;

        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null) {
                Block block = Block.getBlockFromItem(stack.getItem());
                if (block != null && block != Blocks.air) {
                    entries[i] = new PaletteEntry(block, stack.getItemDamage(), equalWeight);
                } else {
                    entries[i] = PaletteEntry.GAP;
                }
            } else {
                entries[i] = PaletteEntry.GAP;
            }
        }

        return new PatternPalette(entries);
    }

    /**
     * Check if the given block/metadata is in this palette's match set. Used during flood-fill to determine if
     * expansion should continue.
     */
    public boolean matches(Block block, int meta) {
        return matchSet.contains(new BlockKey(block, meta));
    }

    /**
     * Pick a palette entry based on a noise value [0, 1]. Uses cumulative thresholds for weighted random selection.
     */
    public PaletteEntry pickByThreshold(float normalizedValue) {
        // Clamp to [0, 1]
        float value = Math.max(0.0f, Math.min(1.0f, normalizedValue));

        for (int i = 0; i < cumulativeThresholds.length; i++) {
            if (value <= cumulativeThresholds[i]) {
                return entries[i];
            }
        }

        // Fallback (should never happen due to clamping)
        return entries[entries.length - 1];
    }

    /**
     * Get a palette entry by index (for grid patterns).
     */
    public PaletteEntry get(int index) {
        if (index < 0 || index >= entries.length) {
            return PaletteEntry.GAP;
        }
        return entries[index];
    }

    /**
     * Get a palette entry by non-gap index. Skips gaps and returns the Nth non-gap entry. This allows patterns to use
     * indices 0, 1, 2... to reference the first, second, third non-gap entries.
     * 
     * @param nonGapIndex Index into non-gap entries (0 = first non-gap, 1 = second non-gap, etc.)
     * @return The palette entry, or GAP if index is out of range
     */
    public PaletteEntry getNonGap(int nonGapIndex) {
        if (nonGapIndex < 0) {
            return PaletteEntry.GAP;
        }

        int currentNonGap = 0;
        for (PaletteEntry entry : entries) {
            if (!entry.isGap) {
                if (currentNonGap == nonGapIndex) {
                    return entry;
                }
                currentNonGap++;
            }
        }

        // If we get here, the index is beyond available non-gap entries
        return PaletteEntry.GAP;
    }

    /**
     * Get the number of non-gap entries in this palette.
     */
    public int getNonGapCount() {
        int count = 0;
        for (PaletteEntry entry : entries) {
            if (!entry.isGap) {
                count++;
            }
        }
        return count;
    }

    /**
     * Get the number of entries in this palette.
     */
    public int size() {
        return entries.length;
    }

    /**
     * Get all entries in this palette.
     */
    public PaletteEntry[] getEntries() {
        return Arrays.copyOf(entries, entries.length);
    }

    @Override
    public String toString() {
        return String.format("PatternPalette{%d entries, %d match blocks}", entries.length, matchSet.size());
    }
}
