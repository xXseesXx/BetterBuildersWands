package portablejim.bbw.utils.noise;

/**
 * Fractal noise functions that combine multiple octaves of noise to create complex patterns. Supports Fractal Brownian
 * Motion (FBM), ridged noise, and turbulence.
 *
 * <p>
 * These functions layer multiple scales of noise together, creating natural-looking patterns with detail at multiple
 * frequencies. Commonly used for terrain generation, clouds, marble textures, and other organic patterns.
 *
 * @author Better Builder's Wands
 */
public class FractalNoise {

    /** Default persistence value (amplitude multiplier per octave) */
    public static final double DEFAULT_PERSISTENCE = 0.5;

    /** Default lacunarity value (frequency multiplier per octave) */
    public static final double DEFAULT_LACUNARITY = 2.0;

    /**
     * Generates Fractal Brownian Motion (FBM) noise using the provided noise function.
     *
     * <p>
     * FBM combines multiple octaves of noise at increasing frequencies and decreasing amplitudes. This creates
     * natural-looking patterns with detail at multiple scales, similar to mountains, clouds, or wood grain.
     *
     * <p>
     * Formula: sum(noise(x * frequency) * amplitude) for each octave
     *
     * @param noise   The base noise generator (Perlin or Simplex)
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers to combine (1-8 recommended)
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public static double fbm(PerlinNoise noise, double x, double z, int octaves) {
        return fbm(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates FBM noise with custom persistence and lacunarity.
     *
     * @param noise       The base noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave (typically 0.5)
     * @param lacunarity  Frequency multiplier per octave (typically 2.0)
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public static double fbm(PerlinNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double maxValue = 0.0;

        for (int i = 0; i < octaves; i++) {
            result += noise.noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        // Normalize to [-1, 1] range
        return result / maxValue;
    }

    /**
     * Generates FBM noise using Simplex noise as the base.
     *
     * @param noise   The base simplex noise generator
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers (1-8 recommended)
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public static double fbm(SimplexNoise noise, double x, double z, int octaves) {
        return fbm(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates FBM noise using Simplex noise with custom parameters.
     *
     * @param noise       The base simplex noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave
     * @param lacunarity  Frequency multiplier per octave
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public static double fbm(SimplexNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double maxValue = 0.0;

        for (int i = 0; i < octaves; i++) {
            result += noise.noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        return result / maxValue;
    }

    /**
     * Generates ridged multi-fractal noise.
     *
     * <p>
     * Ridged noise inverts and squares the noise signal, creating sharp ridges. This is excellent for creating mountain
     * ridges, veins in marble, or cracked surfaces.
     *
     * <p>
     * Formula: (1 - |noise(x * frequency)|)^2 for each octave
     *
     * @param noise   The base noise generator
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers (1-8 recommended)
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double ridged(PerlinNoise noise, double x, double z, int octaves) {
        return ridged(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates ridged noise with custom parameters.
     *
     * @param noise       The base noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave
     * @param lacunarity  Frequency multiplier per octave
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double ridged(PerlinNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double weight = 1.0;

        for (int i = 0; i < octaves; i++) {
            double signal = noise.noise(x * frequency, z * frequency);

            // Invert and square to create ridges
            signal = Math.abs(signal);
            signal = 1.0 - signal;
            signal = signal * signal;

            // Weight successive octaves by previous signal
            signal *= weight;
            weight = signal;

            result += signal * amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        return result;
    }

    /**
     * Generates ridged noise using Simplex noise.
     *
     * @param noise   The base simplex noise generator
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers (1-8 recommended)
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double ridged(SimplexNoise noise, double x, double z, int octaves) {
        return ridged(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates ridged noise using Simplex noise with custom parameters.
     *
     * @param noise       The base simplex noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave
     * @param lacunarity  Frequency multiplier per octave
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double ridged(SimplexNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double weight = 1.0;

        for (int i = 0; i < octaves; i++) {
            double signal = noise.noise(x * frequency, z * frequency);

            signal = Math.abs(signal);
            signal = 1.0 - signal;
            signal = signal * signal;

            signal *= weight;
            weight = signal;

            result += signal * amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        return result;
    }

    /**
     * Generates turbulence noise (sum of absolute values).
     *
     * <p>
     * Turbulence creates chaotic, swirling patterns by taking the absolute value of each octave. Useful for marble,
     * fire, water, and other turbulent effects.
     *
     * <p>
     * Formula: sum(|noise(x * frequency)| * amplitude) for each octave
     *
     * @param noise   The base noise generator
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers (1-8 recommended)
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double turbulence(PerlinNoise noise, double x, double z, int octaves) {
        return turbulence(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates turbulence noise with custom parameters.
     *
     * @param noise       The base noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave
     * @param lacunarity  Frequency multiplier per octave
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double turbulence(PerlinNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;

        for (int i = 0; i < octaves; i++) {
            result += Math.abs(noise.noise(x * frequency, z * frequency)) * amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        return result;
    }

    /**
     * Generates turbulence noise using Simplex noise.
     *
     * @param noise   The base simplex noise generator
     * @param x       X coordinate in noise space
     * @param z       Z coordinate in noise space
     * @param octaves Number of noise layers (1-8 recommended)
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double turbulence(SimplexNoise noise, double x, double z, int octaves) {
        return turbulence(noise, x, z, octaves, DEFAULT_PERSISTENCE, DEFAULT_LACUNARITY);
    }

    /**
     * Generates turbulence noise using Simplex noise with custom parameters.
     *
     * @param noise       The base simplex noise generator
     * @param x           X coordinate in noise space
     * @param z           Z coordinate in noise space
     * @param octaves     Number of noise layers (1-8 recommended)
     * @param persistence Amplitude multiplier per octave
     * @param lacunarity  Frequency multiplier per octave
     * @return Noise value in the approximate range [0.0, 1.0]
     */
    public static double turbulence(SimplexNoise noise, double x, double z, int octaves, double persistence,
            double lacunarity) {
        octaves = clampOctaves(octaves);

        double result = 0.0;
        double amplitude = 1.0;
        double frequency = 1.0;

        for (int i = 0; i < octaves; i++) {
            result += Math.abs(noise.noise(x * frequency, z * frequency)) * amplitude;

            amplitude *= persistence;
            frequency *= lacunarity;
        }

        return result;
    }

    /**
     * Clamps octaves to a reasonable range to prevent excessive computation.
     */
    private static int clampOctaves(int octaves) {
        return Math.max(1, Math.min(8, octaves));
    }
}
