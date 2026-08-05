package portablejim.bbw.core.pattern;

import java.util.Random;

/**
 * True random pattern - each block position gets a random selection from the palette.
 * Uses position-based seeding for deterministic but random-looking results.
 */
public class RandomPattern implements IPlacementPattern {

    private final String name;
    private final long baseSeed;

    /**
     * Create a random pattern.
     * 
     * @param name     Pattern name
     * @param baseSeed Base seed for randomization
     */
    public RandomPattern(String name, long baseSeed) {
        this.name = name;
        this.baseSeed = baseSeed;
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Create a deterministic but position-dependent random value
        // This ensures the same position always gets the same block (important for chunk loading)
        long seed = worldSeed ^ baseSeed ^ ((long) relU << 32) ^ relV;
        Random random = new Random(seed);
        
        // Generate random value [0, 1)
        float randomValue = random.nextFloat();
        
        // Use palette's threshold-based selection (respects weights/stacksize)
        return palette.pickByThreshold(randomValue);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return String.format("RandomPattern{name='%s', seed=%d}", name, baseSeed);
    }
}
