package portablejim.bbw.core.pattern;

/**
 * Interface for placement patterns. A pattern determines which palette entry to place at each (u, v) coordinate in the
 * placement plane.
 */
public interface IPlacementPattern {

    /**
     * Sample the pattern at the given plane coordinates.
     * 
     * @param relU      U-axis coordinate within the placement plane, relative to clicked block (0,0)
     * @param relV      V-axis coordinate within the placement plane, relative to clicked block (0,0)
     * @param palette   The palette to sample from
     * @param worldSeed World seed for deterministic noise
     * @return The palette entry to place at this position (may be a gap)
     */
    PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed);

    /**
     * Get a human-readable name for this pattern.
     */
    String getName();
}
