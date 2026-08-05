package portablejim.bbw.core.pattern;

import java.util.Random;

import net.minecraft.world.gen.NoiseGeneratorSimplex;

/**
 * Noise-based pattern using simplex noise. Uses weighted threshold selection to map noise values to palette entries.
 */
public class NoisePattern implements IPlacementPattern {

    private final String name;
    private final double frequency;
    private final int octaves;
    private final NoiseGeneratorSimplex[] noiseGenerators;

    /**
     * Create a noise pattern.
     * 
     * @param name      Pattern name
     * @param frequency Base frequency (higher = more variation)
     * @param octaves   Number of octaves (layers) for fractal noise
     * @param seed      Random seed for noise generation
     */
    public NoisePattern(String name, double frequency, int octaves, long seed) {
        this.name = name;
        this.frequency = frequency;
        this.octaves = Math.max(1, octaves);

        // Create noise generators for each octave
        this.noiseGenerators = new NoiseGeneratorSimplex[this.octaves];
        Random random = new Random(seed);
        for (int i = 0; i < this.octaves; i++) {
            this.noiseGenerators[i] = new NoiseGeneratorSimplex(random);
        }
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Generate fractal noise value
        double noiseValue = sampleNoise(relU, relV);

        // Normalize to [0, 1]
        double normalized = (noiseValue + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(1.0, normalized));

        // Use palette's threshold-based selection
        return palette.pickByThreshold((float) normalized);
    }

    /**
     * Sample multi-octave fractal noise at the given coordinates. Returns value in range [-1, 1].
     */
    private double sampleNoise(int u, int v) {
        double total = 0.0;
        double amplitude = 1.0;
        double maxAmplitude = 0.0;
        double freq = frequency;

        for (int octave = 0; octave < octaves; octave++) {
            // Sample noise at current frequency
            double x = u * freq;
            double y = v * freq;

            // NoiseGeneratorSimplex.func_151605_a is the 2D noise method
            double sample = noiseGenerators[octave].func_151605_a(x, y);

            total += sample * amplitude;
            maxAmplitude += amplitude;

            // Each octave has double frequency and half amplitude
            freq *= 2.0;
            amplitude *= 0.5;
        }

        // Normalize by total amplitude
        return total / maxAmplitude;
    }

    @Override
    public String getName() {
        return name;
    }

    public double getFrequency() {
        return frequency;
    }

    public int getOctaves() {
        return octaves;
    }

    @Override
    public String toString() {
        return String.format("NoisePattern{name='%s', freq=%.2f, octaves=%d}", name, frequency, octaves);
    }
}
