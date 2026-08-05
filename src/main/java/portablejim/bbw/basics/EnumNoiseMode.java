package portablejim.bbw.basics;

/**
 * Noise mode for pattern wands - determines how noise patterns are offset.
 */
public enum EnumNoiseMode {
    FIXED(0, "Fixed"),           // Pattern stays fixed relative to placement start
    WORLD(1, "World"),           // Pattern aligned to world coordinates
    RANDOM(2, "Random");         // Random offset each time

    public final int id;
    public final String name;

    EnumNoiseMode(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public static EnumNoiseMode fromId(int id) {
        for (EnumNoiseMode mode : values()) {
            if (mode.id == id) {
                return mode;
            }
        }
        return FIXED;
    }

    public EnumNoiseMode next() {
        int nextIndex = (ordinal() + 1) % values().length;
        return values()[nextIndex];
    }
}
