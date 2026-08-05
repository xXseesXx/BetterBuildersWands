package portablejim.bbw.core.items;

import net.minecraft.item.ItemStack;

import portablejim.bbw.core.pattern.IPlacementPattern;
import portablejim.bbw.core.pattern.PatternPalette;

/**
 * Interface for pattern-based wands. Extends IWandItem with pattern selection capabilities.
 */
public interface IPatternWandItem extends IWandItem {

    /**
     * Get the currently selected pattern for this wand.
     */
    IPlacementPattern getPattern(ItemStack wand);

    /**
     * Get the palette for the currently selected pattern.
     */
    PatternPalette getPalette(ItemStack wand);

    /**
     * Cycle to the next/previous pattern.
     * 
     * @param wand    The wand item
     * @param forward True to cycle forward, false to cycle backward
     */
    void cyclePattern(ItemStack wand, boolean forward);

    /**
     * Get the pattern ID (for display/persistence).
     */
    String getPatternId(ItemStack wand);
}
