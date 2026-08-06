package portablejim.bbw.utils.noise;

import java.util.Random;

/**
 * Simplex Noise implementation based on Ken Perlin's 2001 algorithm. Simplex noise has less directional artifacts than
 * Perlin noise and better computational complexity.
 *
 * <p>
 * This implementation is deterministic (same seed produces same output) and thread-safe when using separate instances
 * per thread.
 *
 * <p>
 * Reference: Ken Perlin, "Simplex Noise Demystified" by Stefan Gustavson
 * https://weber.itn.liu.se/~stegu/simplexnoise/simplexnoise.pdf
 *
 * @author Better Builder's Wands
 */
public class SimplexNoise {

    private final int[] perm;
    private final int[] permMod12;

    // Skewing and unskewing factors for 2D
    private static final double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
    private static final double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;

    // Skewing and unskewing factors for 3D
    private static final double F3 = 1.0 / 3.0;
    private static final double G3 = 1.0 / 6.0;

    // Gradient vectors for 3D (pointing to mid-edge of a cube)
    private static final int[][] GRAD3 = { { 1, 1, 0 }, { -1, 1, 0 }, { 1, -1, 0 }, { -1, -1, 0 }, { 1, 0, 1 },
            { -1, 0, 1 }, { 1, 0, -1 }, { -1, 0, -1 }, { 0, 1, 1 }, { 0, -1, 1 }, { 0, 1, -1 }, { 0, -1, -1 } };

    /**
     * Creates a new Simplex noise generator with the specified seed.
     *
     * @param seed Random seed for noise generation. Same seed produces identical output.
     */
    public SimplexNoise(long seed) {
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

        // Duplicate permutation array
        perm = new int[512];
        permMod12 = new int[512];
        for (int i = 0; i < 512; i++) {
            perm[i] = p[i & 255];
            permMod12[i] = perm[i] % 12;
        }
    }

    /**
     * Generates 2D Simplex noise at the specified coordinates.
     *
     * <p>
     * Simplex noise has fewer directional artifacts than Perlin noise and is computationally more efficient in higher
     * dimensions.
     *
     * @param xin X coordinate in noise space
     * @param yin Y coordinate in noise space
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public double noise(double xin, double yin) {
        double n0, n1, n2; // Noise contributions from the three corners

        // Skew the input space to determine which simplex cell we're in
        double s = (xin + yin) * F2;
        int i = fastFloor(xin + s);
        int j = fastFloor(yin + s);

        double t = (i + j) * G2;
        double X0 = i - t; // Unskew the cell origin back to (x,y) space
        double Y0 = j - t;
        double x0 = xin - X0; // The x,y distances from the cell origin
        double y0 = yin - Y0;

        // Determine which simplex we are in (lower or upper triangle)
        int i1, j1;
        if (x0 > y0) {
            i1 = 1;
            j1 = 0;
        } else {
            i1 = 0;
            j1 = 1;
        }

        // Offsets for middle corner in (x,y) unskewed coords
        double x1 = x0 - i1 + G2;
        double y1 = y0 - j1 + G2;
        // Offsets for last corner in (x,y) unskewed coords
        double x2 = x0 - 1.0 + 2.0 * G2;
        double y2 = y0 - 1.0 + 2.0 * G2;

        // Work out the hashed gradient indices of the three simplex corners
        int ii = i & 255;
        int jj = j & 255;
        int gi0 = permMod12[ii + perm[jj]];
        int gi1 = permMod12[ii + i1 + perm[jj + j1]];
        int gi2 = permMod12[ii + 1 + perm[jj + 1]];

        // Calculate the contribution from the three corners
        double t0 = 0.5 - x0 * x0 - y0 * y0;
        if (t0 < 0) {
            n0 = 0.0;
        } else {
            t0 *= t0;
            n0 = t0 * t0 * dot2d(gi0, x0, y0);
        }

        double t1 = 0.5 - x1 * x1 - y1 * y1;
        if (t1 < 0) {
            n1 = 0.0;
        } else {
            t1 *= t1;
            n1 = t1 * t1 * dot2d(gi1, x1, y1);
        }

        double t2 = 0.5 - x2 * x2 - y2 * y2;
        if (t2 < 0) {
            n2 = 0.0;
        } else {
            t2 *= t2;
            n2 = t2 * t2 * dot2d(gi2, x2, y2);
        }

        // Add contributions from each corner to get the final noise value
        // The result is scaled to return values in the range [-1,1]
        return 70.0 * (n0 + n1 + n2);
    }

    /**
     * Generates 3D Simplex noise at the specified coordinates.
     *
     * <p>
     * 3D Simplex noise is more efficient than 3D Perlin noise and has fewer directional artifacts.
     *
     * @param xin X coordinate in noise space
     * @param yin Y coordinate in noise space
     * @param zin Z coordinate in noise space
     * @return Noise value in the approximate range [-1.0, 1.0]
     */
    public double noise(double xin, double yin, double zin) {
        double n0, n1, n2, n3; // Noise contributions from the four corners

        // Skew the input space to determine which simplex cell we're in
        double s = (xin + yin + zin) * F3;
        int i = fastFloor(xin + s);
        int j = fastFloor(yin + s);
        int k = fastFloor(zin + s);

        double t = (i + j + k) * G3;
        double X0 = i - t; // Unskew the cell origin back to (x,y,z) space
        double Y0 = j - t;
        double Z0 = k - t;
        double x0 = xin - X0; // The x,y,z distances from the cell origin
        double y0 = yin - Y0;
        double z0 = zin - Z0;

        // Determine which simplex we are in
        int i1, j1, k1; // Offsets for second corner of simplex in (i,j,k) coords
        int i2, j2, k2; // Offsets for third corner of simplex in (i,j,k) coords

        if (x0 >= y0) {
            if (y0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 1;
                k2 = 0;
            } else if (x0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            } else {
                i1 = 0;
                j1 = 0;
                k1 = 1;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            }
        } else {
            if (y0 < z0) {
                i1 = 0;
                j1 = 0;
                k1 = 1;
                i2 = 0;
                j2 = 1;
                k2 = 1;
            } else if (x0 < z0) {
                i1 = 0;
                j1 = 1;
                k1 = 0;
                i2 = 0;
                j2 = 1;
                k2 = 1;
            } else {
                i1 = 0;
                j1 = 1;
                k1 = 0;
                i2 = 1;
                j2 = 1;
                k2 = 0;
            }
        }

        // Offsets for corners in (x,y,z) coords
        double x1 = x0 - i1 + G3;
        double y1 = y0 - j1 + G3;
        double z1 = z0 - k1 + G3;
        double x2 = x0 - i2 + 2.0 * G3;
        double y2 = y0 - j2 + 2.0 * G3;
        double z2 = z0 - k2 + 2.0 * G3;
        double x3 = x0 - 1.0 + 3.0 * G3;
        double y3 = y0 - 1.0 + 3.0 * G3;
        double z3 = z0 - 1.0 + 3.0 * G3;

        // Work out the hashed gradient indices of the four simplex corners
        int ii = i & 255;
        int jj = j & 255;
        int kk = k & 255;
        int gi0 = permMod12[ii + perm[jj + perm[kk]]];
        int gi1 = permMod12[ii + i1 + perm[jj + j1 + perm[kk + k1]]];
        int gi2 = permMod12[ii + i2 + perm[jj + j2 + perm[kk + k2]]];
        int gi3 = permMod12[ii + 1 + perm[jj + 1 + perm[kk + 1]]];

        // Calculate the contribution from the four corners
        double t0 = 0.6 - x0 * x0 - y0 * y0 - z0 * z0;
        if (t0 < 0) {
            n0 = 0.0;
        } else {
            t0 *= t0;
            n0 = t0 * t0 * dot3d(GRAD3[gi0], x0, y0, z0);
        }

        double t1 = 0.6 - x1 * x1 - y1 * y1 - z1 * z1;
        if (t1 < 0) {
            n1 = 0.0;
        } else {
            t1 *= t1;
            n1 = t1 * t1 * dot3d(GRAD3[gi1], x1, y1, z1);
        }

        double t2 = 0.6 - x2 * x2 - y2 * y2 - z2 * z2;
        if (t2 < 0) {
            n2 = 0.0;
        } else {
            t2 *= t2;
            n2 = t2 * t2 * dot3d(GRAD3[gi2], x2, y2, z2);
        }

        double t3 = 0.6 - x3 * x3 - y3 * y3 - z3 * z3;
        if (t3 < 0) {
            n3 = 0.0;
        } else {
            t3 *= t3;
            n3 = t3 * t3 * dot3d(GRAD3[gi3], x3, y3, z3);
        }

        // Add contributions from each corner to get the final noise value
        // The result is scaled to return values in the range [-1,1]
        return 32.0 * (n0 + n1 + n2 + n3);
    }

    /**
     * Fast floor function (faster than Math.floor for positive and negative numbers).
     */
    private int fastFloor(double x) {
        int xi = (int) x;
        return x < xi ? xi - 1 : xi;
    }

    /**
     * Gradient dot product for 2D simplex noise.
     */
    private double dot2d(int g, double x, double y) {
        int[] grad = GRAD3[g];
        return grad[0] * x + grad[1] * y;
    }

    /**
     * Gradient dot product for 3D simplex noise.
     */
    private double dot3d(int[] g, double x, double y, double z) {
        return g[0] * x + g[1] * y + g[2] * z;
    }
}
