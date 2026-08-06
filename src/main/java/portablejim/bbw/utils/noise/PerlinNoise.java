package portablejim.bbw.utils.noise;

import java.util.Random;

/**
 * Improved Perlin Noise implementation based on Ken Perlin's 2002 paper. Generates smooth, continuous pseudo-random
 * noise suitable for natural-looking patterns.
 *
 * <p>
 * This implementation is deterministic (same seed produces same output) and thread-safe when using separate instances
 * per thread.
 *
 * <p>
 * Reference: Ken Perlin, "Improving Noise" (2002) http://mrl.nyu.edu/~perlin/paper445.pdf
 *
 * @author Better Builder's Wands
 */
public class PerlinNoise {

    private final int[] permutation;

    /**
     * Creates a new Perlin noise generator with the specified seed.
     *
     * @param seed Random seed for noise generation. Same seed produces identical output.
     */
    public PerlinNoise(long seed) {
        // Initialize permutation table from seed
        Random rand = new Random(seed);
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }

        // Fisher-Yates shuffle
        for (int i = 255; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            int temp = p[i];
            p[i] = p[j];
            p[j] = temp;
        }

        // Duplicate for overflow handling
        permutation = new int[512];
        for (int i = 0; i < 512; i++) {
            permutation[i] = p[i % 256];
        }
    }

    /**
     * Generates 2D Perlin noise at the specified coordinates.
     *
     * <p>
     * The noise is continuous and smooth, with gradual transitions between values. Typical use cases include terrain
     * generation, texture synthesis, and pattern creation.
     *
     * @param x X coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Noise value in the range [-1.0, 1.0]
     */
    public double noise(double x, double z) {
        // Find unit grid cell containing point
        int X = ((int) Math.floor(x)) & 255;
        int Z = ((int) Math.floor(z)) & 255;

        // Get relative position within cell
        x -= Math.floor(x);
        z -= Math.floor(z);

        // Compute fade curves for smooth interpolation
        double u = fade(x);
        double v = fade(z);

        // Hash coordinates of 4 square corners
        int aa = permutation[permutation[X] + Z];
        int ab = permutation[permutation[X] + Z + 1];
        int ba = permutation[permutation[X + 1] + Z];
        int bb = permutation[permutation[X + 1] + Z + 1];

        // Blend results from 4 corners of square
        double x1 = lerp(u, grad2d(aa, x, z), grad2d(ba, x - 1, z));
        double x2 = lerp(u, grad2d(ab, x, z - 1), grad2d(bb, x - 1, z - 1));

        return lerp(v, x1, x2);
    }

    /**
     * Generates 3D Perlin noise at the specified coordinates.
     *
     * <p>
     * 3D noise is useful for volumetric effects, animated 2D noise (using third dimension as time), and more complex
     * pattern generation.
     *
     * @param x X coordinate in noise space
     * @param y Y coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Noise value in the range [-1.0, 1.0]
     */
    public double noise(double x, double y, double z) {
        // Find unit cube containing point
        int X = ((int) Math.floor(x)) & 255;
        int Y = ((int) Math.floor(y)) & 255;
        int Z = ((int) Math.floor(z)) & 255;

        // Get relative position within cube
        x -= Math.floor(x);
        y -= Math.floor(y);
        z -= Math.floor(z);

        // Compute fade curves
        double u = fade(x);
        double v = fade(y);
        double w = fade(z);

        // Hash coordinates of 8 cube corners
        int a = permutation[X] + Y;
        int aa = permutation[a] + Z;
        int ab = permutation[a + 1] + Z;
        int b = permutation[X + 1] + Y;
        int ba = permutation[b] + Z;
        int bb = permutation[b + 1] + Z;

        // Blend results from 8 corners of cube
        double x1 = lerp(u, grad3d(permutation[aa], x, y, z), grad3d(permutation[ba], x - 1, y, z));
        double x2 = lerp(u, grad3d(permutation[ab], x, y - 1, z), grad3d(permutation[bb], x - 1, y - 1, z));
        double y1 = lerp(v, x1, x2);

        x1 = lerp(u, grad3d(permutation[aa + 1], x, y, z - 1), grad3d(permutation[ba + 1], x - 1, y, z - 1));
        x2 = lerp(u, grad3d(permutation[ab + 1], x, y - 1, z - 1), grad3d(permutation[bb + 1], x - 1, y - 1, z - 1));
        double y2 = lerp(v, x1, x2);

        return lerp(w, y1, y2);
    }

    /**
     * Improved fade function: 6t^5 - 15t^4 + 10t^3 This provides smooth interpolation with zero first and second
     * derivatives at t=0 and t=1.
     */
    private double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    /**
     * Linear interpolation between two values.
     */
    private double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    /**
     * Gradient function for 2D noise. Computes dot product between pseudo-random gradient vector and distance vector.
     */
    private double grad2d(int hash, double x, double z) {
        // Use bottom 2 bits to select gradient direction
        int h = hash & 3;
        double u = (h & 1) == 0 ? x : z;
        double v = (h & 1) == 0 ? z : x;
        return ((h & 2) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    /**
     * Gradient function for 3D noise. Uses 12 edge gradients of a cube for better distribution.
     */
    private double grad3d(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
