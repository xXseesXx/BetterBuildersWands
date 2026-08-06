package portablejim.bbw.utils.noise;

import java.util.Random;

/**
 * Voronoi/Worley Noise implementation for cellular pattern generation. Produces patterns based on distance to nearest
 * randomly-placed points in a grid.
 *
 * <p>
 * This implementation is deterministic (same seed produces same output) and thread-safe when using separate instances
 * per thread.
 *
 * <p>
 * Reference: Steven Worley, "A Cellular Texture Basis Function" (1996)
 *
 * @author Better Builder's Wands
 */
public class VoronoiNoise {

    private final long seed;

    /**
     * Creates a new Voronoi noise generator with the specified seed.
     *
     * @param seed Random seed for noise generation. Same seed produces identical output.
     */
    public VoronoiNoise(long seed) {
        this.seed = seed;
    }

    /**
     * Gets the unique ID of the nearest Voronoi cell at the specified coordinates.
     *
     * <p>
     * Points that are closest to the same random feature point will return the same cell ID. This is useful for
     * creating regions with consistent properties.
     *
     * @param x X coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Unique cell ID (positive integer)
     */
    public int getCellId(double x, double z) {
        // Find grid cell containing the point
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);

        double minDist = Double.MAX_VALUE;
        int nearestId = 0;

        // Check 3x3 neighborhood to handle edge cases
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;

                // Generate deterministic feature point in this cell
                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);

                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();

                // Calculate distance to feature point
                double dist = distanceSquared(x, z, px, pz);

                if (dist < minDist) {
                    minDist = dist;
                    nearestId = (int) (cellSeed & 0x7FFFFFFF); // Ensure positive
                }
            }
        }

        return nearestId;
    }

    /**
     * Gets the distance to the nearest Voronoi feature point at the specified coordinates.
     *
     * <p>
     * This creates cellular patterns where the value represents how far a point is from the nearest cell center. Useful
     * for creating organic patterns like cracked earth, cellular structures, or stone textures.
     *
     * @param x X coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Normalized distance value in the approximate range [0.0, 1.0]
     */
    public double getDistance(double x, double z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);

        double minDist = Double.MAX_VALUE;

        // Check 3x3 neighborhood
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;

                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);

                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();

                double dist = distance(x, z, px, pz);
                minDist = Math.min(minDist, dist);
            }
        }

        // Normalize to [0, 1] range (theoretical max distance is ~1.4, but typically much less)
        return Math.min(1.0, minDist / 1.4);
    }

    /**
     * Gets the distance to the second-nearest Voronoi feature point.
     *
     * <p>
     * This can be used to create cell boundary effects by comparing the distance to the nearest and second-nearest
     * points.
     *
     * @param x X coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Normalized distance value in the approximate range [0.0, 1.0]
     */
    public double getSecondDistance(double x, double z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);

        double minDist = Double.MAX_VALUE;
        double secondMinDist = Double.MAX_VALUE;

        // Check 3x3 neighborhood
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;

                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);

                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();

                double dist = distance(x, z, px, pz);

                if (dist < minDist) {
                    secondMinDist = minDist;
                    minDist = dist;
                } else if (dist < secondMinDist) {
                    secondMinDist = dist;
                }
            }
        }

        return Math.min(1.0, secondMinDist / 1.4);
    }

    /**
     * Gets the difference between second-nearest and nearest distance. This is useful for highlighting cell boundaries.
     *
     * @param x X coordinate in noise space
     * @param z Z coordinate in noise space
     * @return Edge distance value, higher values indicate cell boundaries
     */
    public double getEdgeDistance(double x, double z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);

        double minDist = Double.MAX_VALUE;
        double secondMinDist = Double.MAX_VALUE;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;

                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);

                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();

                double dist = distance(x, z, px, pz);

                if (dist < minDist) {
                    secondMinDist = minDist;
                    minDist = dist;
                } else if (dist < secondMinDist) {
                    secondMinDist = dist;
                }
            }
        }

        return secondMinDist - minDist;
    }

    /**
     * Euclidean distance between two 2D points.
     */
    private double distance(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Squared Euclidean distance (faster when you don't need the actual distance).
     */
    private double distanceSquared(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return dx * dx + dz * dz;
    }

    /**
     * Hash function to generate deterministic pseudo-random seed for each cell. Uses MurmurHash3-inspired mixing for
     * good distribution.
     */
    private long hash(int x, int z, long seed) {
        long h = seed;
        h = h * 31 + x;
        h = h * 31 + z;
        h ^= h >>> 16;
        h *= 0x85ebca6bL;
        h ^= h >>> 13;
        h *= 0xc2b2ae35L;
        h ^= h >>> 16;
        return h;
    }
}
