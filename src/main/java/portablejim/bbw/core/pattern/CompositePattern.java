package portablejim.bbw.core.pattern;

import java.util.Random;

/**
 * Composite pattern that layers a base pattern with an overlay pattern. Useful for creating textured walls (e.g., brick
 * base with moss overlay).
 */
public class CompositePattern implements IPlacementPattern {

    private final String name;
    private final IPlacementPattern basePattern;
    private final IPlacementPattern overlayPattern;
    private final float overlayInfluence;
    private final Random random;

    /**
     * Create a composite pattern.
     * 
     * @param name             Pattern name
     * @param basePattern      Base pattern (usually a grid)
     * @param overlayPattern   Overlay pattern (usually noise)
     * @param overlayInfluence How much the overlay affects the result (0.0 = base only, 1.0 = overlay only)
     * @param seed             Random seed for blending
     */
    public CompositePattern(String name, IPlacementPattern basePattern, IPlacementPattern overlayPattern,
            float overlayInfluence, long seed) {
        this.name = name;
        this.basePattern = basePattern;
        this.overlayPattern = overlayPattern;
        this.overlayInfluence = Math.max(0.0f, Math.min(1.0f, overlayInfluence));
        this.random = new Random(seed);
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Sample both patterns
        PaletteEntry baseEntry = basePattern.sample(relU, relV, palette, worldSeed);
        PaletteEntry overlayEntry = overlayPattern.sample(relU, relV, palette, worldSeed);

        // If base is a gap, return gap
        if (baseEntry.isGap) {
            return PaletteEntry.gap();
        }

        // If overlay is a gap, return base
        if (overlayEntry.isGap) {
            return baseEntry;
        }

        // Blend based on influence
        // Use deterministic random based on position
        random.setSeed(worldSeed + relU * 31L + relV * 17L);
        float roll = random.nextFloat();

        // If roll is less than influence, use overlay; otherwise use base
        return roll < overlayInfluence ? overlayEntry : baseEntry;
    }

    @Override
    public String getName() {
        return name;
    }

    public IPlacementPattern getBasePattern() {
        return basePattern;
    }

    public IPlacementPattern getOverlayPattern() {
        return overlayPattern;
    }

    public float getOverlayInfluence() {
        return overlayInfluence;
    }

    @Override
    public String toString() {
        return String.format("CompositePattern{name='%s', influence=%.2f}", name, overlayInfluence);
    }
}
