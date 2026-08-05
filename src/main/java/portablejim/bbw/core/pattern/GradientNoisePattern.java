package portablejim.bbw.core.pattern;

import java.util.Random;

import net.minecraft.world.gen.NoiseGeneratorSimplex;

/**
 * Gradient noise pattern that assigns blocks based on elevation ranges, like terrain generation.
 * Each block in the palette gets assigned a height range, and noise determines the "elevation" at each position.
 */
public class GradientNoisePattern implements IPlacementPattern {

    private final String name;
    private final double frequency;
    private final int octaves;
    private final NoiseGeneratorSimplex[] noiseGenerators;

    /**
     * Create a gradient noise pattern.
     * 
     * @param name      Pattern name
     * @param frequency Base frequency (lower = larger gradients, higher = more variation)
     * @param octaves   Number of octaves for fractal noise
     * @param seed      Random seed
     */
    public GradientNoisePattern(String name, double frequency, int octaves, long seed) {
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
        // Generate fractal noise value to create "elevation"
        double elevation = sampleNoise(relU, relV);

        // Normalize to [0, 1] - this is our "height" value
        double normalized = (elevation + 1.0) * 0.5;
        normalized = Math.max(0.0, Math.min(1.0, normalized));

        // Map elevation to palette entry
        // Each block gets an equal-sized height range based on its weight
        return palette.pickByThreshold((float) normalized);
    }

    /**
     * Sample multi-octave fractal noise at the given coordinates.
     * Returns value in range [-1, 1].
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

            // Each octave has double frequency and half amplitude (standard fractal noise)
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
        return String.format("GradientNoisePattern{name='%s', freq=%.3f, octaves=%d}", name, frequency, octaves);
    }
}
