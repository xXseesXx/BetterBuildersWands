package portablejim.bbw.core.pattern;

/**
 * Grid-based pattern that tiles a rectangular grid of palette indices. Supports gaps (represented as -1 in the cells
 * array).
 */
public class GridPattern implements IPlacementPattern {

    private final String name;
    private final int width;
    private final int height;
    private final int[] cells; // Palette indices, -1 for gap

    /**
     * Create a grid pattern.
     * 
     * @param name   Pattern name
     * @param width  Grid width
     * @param height Grid height
     * @param cells  Array of palette indices (length = width * height), -1 = gap
     */
    public GridPattern(String name, int width, int height, int[] cells) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Grid dimensions must be positive");
        }
        if (cells.length != width * height) {
            throw new IllegalArgumentException(
                    String.format(
                            "Cell array length (%d) must equal width * height (%d * %d = %d)",
                            cells.length,
                            width,
                            height,
                            width * height));
        }

        this.name = name;
        this.width = width;
        this.height = height;
        this.cells = cells.clone();
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Use floorMod for proper tiling with negative coordinates
        int u = Math.floorMod(relU, height);
        int v = Math.floorMod(relV, width);

        // cells are stored row-major: index = u * width + v
        int index = u * width + v;
        int paletteIndex = cells[index];

        if (paletteIndex < 0) {
            return PaletteEntry.gap();
        }

        // Use getNonGap to skip gaps in the palette
        return palette.getNonGap(paletteIndex);
    }

    @Override
    public String getName() {
        return name;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int[] getCells() {
        return cells.clone();
    }

    @Override
    public String toString() {
        return String.format("GridPattern{name='%s', %dx%d}", name, width, height);
    }
}
