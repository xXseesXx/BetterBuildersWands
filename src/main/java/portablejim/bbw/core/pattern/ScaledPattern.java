package portablejim.bbw.core.pattern;

/**
 * Wrapper pattern that scales another pattern by a given factor. Each cell in the base pattern is repeated scale x
 * scale times.
 */
public class ScaledPattern implements IPlacementPattern {

    private final IPlacementPattern basePattern;
    private final int scale;
    private final String name;

    /**
     * Create a scaled pattern.
     * 
     * @param basePattern The pattern to scale
     * @param scale       Scale factor (1 = normal, 2 = each cell becomes 2x2, etc.)
     */
    public ScaledPattern(IPlacementPattern basePattern, int scale) {
        this.basePattern = basePattern;
        this.scale = Math.max(1, scale);
        this.name = basePattern.getName() + " (×" + this.scale + ")";
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Divide coordinates by scale to get base pattern coordinates
        int baseU = Math.floorDiv(relU, scale);
        int baseV = Math.floorDiv(relV, scale);

        return basePattern.sample(baseU, baseV, palette, worldSeed);
    }

    @Override
    public String getName() {
        return name;
    }

    public IPlacementPattern getBasePattern() {
        return basePattern;
    }

    public int getScale() {
        return scale;
    }

    @Override
    public String toString() {
        return String.format("ScaledPattern{base=%s, scale=%d}", basePattern.getName(), scale);
    }
}
