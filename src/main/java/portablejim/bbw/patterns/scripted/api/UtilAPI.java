package portablejim.bbw.patterns.scripted.api;

/**
 * Utility API for scripted patterns.
 * <p>
 * Provides mathematical utility functions for use in Lua pattern scripts, including hashing, distance calculations,
 * range mapping, and clamping.
 * <p>
 * <b>Available in Lua as:</b> {@code util}
 * <p>
 * <b>Example Usage:</b>
 * 
 * <pre>
 * {@code
 * -- Deterministic randomness
 * local h = util.hash(x, z)
 * if h % 10 < 3 then  -- 30% chance
 *     return 1
 * end
 * 
 * -- Circular pattern
 * local dist = util.distance(relX, relZ, 0, 0)
 * if dist < 10 then
 *     return 0
 * end
 * 
 * -- Map noise to palette range
 * local noise_val = noise.perlin(x, z)
 * return util.map(noise_val, -1, 1, 0, 2)
 * }
 * </pre>
 *
 * @since 1.0.0
 */
public class UtilAPI {

    /**
     * Computes a deterministic hash for 2D coordinates.
     * <p>
     * Uses a fast integer hash algorithm to produce consistent pseudorandom values for the same input coordinates.
     * Useful for creating deterministic random patterns without using noise functions.
     * <p>
     * <b>Properties:</b>
     * <ul>
     * <li>Deterministic: same input always produces same output</li>
     * <li>Well-distributed: neighboring coordinates produce very different hashes</li>
     * <li>Fast: pure integer arithmetic, no floating-point operations</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- 30% chance of selecting block 1
     * local h = util.hash(x, z)
     * if math.abs(h) % 10 < 3 then
     *     return 1
     * end
     * 
     * -- Deterministic checkerboard with noise
     * local h = util.hash(x, z)
     * if h % 2 == 0 then
     *     return 0
     * else
     *     return 1
     * end
     * }
     * </pre>
     *
     * @param x the X coordinate (integer world coordinate)
     * @param z the Z coordinate (integer world coordinate)
     * @return deterministic hash value (integer)
     */
    public int hash(double x, double z) {
        int ix = (int) x;
        int iz = (int) z;
        int h = ix * 374761393 + iz * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }

    /**
     * Computes a deterministic hash for 3D coordinates.
     * <p>
     * Similar to {@link #hash(double, double)} but works with three dimensions. Useful for volumetric patterns like ore
     * veins or 3D structures.
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Ore vein with random pockets
     * local h = util.hash3d(x, y, z)
     * local base_noise = noise.perlin3d(x * 0.05, y * 0.05, z * 0.05)
     * 
     * if base_noise > 0.6 and math.abs(h) % 100 < 20 then
     *     return 1  -- Ore
     * end
     * return 0  -- Stone
     * }
     * </pre>
     *
     * @param x the X coordinate (integer world coordinate)
     * @param y the Y coordinate (integer world coordinate)
     * @param z the Z coordinate (integer world coordinate)
     * @return deterministic hash value (integer)
     */
    public int hash3d(double x, double y, double z) {
        int ix = (int) x;
        int iy = (int) y;
        int iz = (int) z;
        int h = ix * 374761393 + iy * 668265263 + iz * 1771875;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }

    /**
     * Calculates Euclidean distance between two 2D points.
     * <p>
     * Computes the straight-line distance using the Pythagorean theorem: {@code sqrt((x2-x1)² + (y2-y1)²)}
     * <p>
     * <b>Use Cases:</b>
     * <ul>
     * <li>Circular patterns</li>
     * <li>Radial gradients</li>
     * <li>Distance-based thresholds</li>
     * <li>Ripple effects</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Concentric circles
     * local dist = util.distance(relX, relZ, 0, 0)
     * local ring = math.floor(dist / 5)
     * return ring % palette.size()
     * 
     * -- Radial fade
     * local dist = util.distance(relX, relZ, centerX, centerZ)
     * local fade = util.clamp(dist / maxRadius, 0, 1)
     * return util.map(fade, 0, 1, 0, palette.size() - 1)
     * }
     * </pre>
     *
     * @param x1 the X coordinate of the first point
     * @param y1 the Y coordinate of the first point
     * @param x2 the X coordinate of the second point
     * @param y2 the Y coordinate of the second point
     * @return the Euclidean distance between the two points
     */
    public double distance(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Calculates Manhattan (taxicab) distance between two 2D points.
     * <p>
     * Computes the sum of absolute differences: {@code |x2-x1| + |y2-y1|}
     * <p>
     * Manhattan distance represents the distance when you can only move horizontally or vertically (like on a city
     * grid), not diagonally.
     * <p>
     * <b>Advantages:</b>
     * <ul>
     * <li>Faster than Euclidean distance (no square root)</li>
     * <li>Creates diamond-shaped patterns</li>
     * <li>Better for grid-based logic</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Diamond pattern
     * local dist = util.manhattan(relX, relZ, 0, 0)
     * if dist <= 10 then
     *     return 0  -- Inner diamond
     * else
     *     return 1  -- Outer area
     * end
     * 
     * -- Grid distance zones
     * local dist = util.manhattan(relX, relZ, 0, 0)
     * return math.floor(dist / 5) % palette.size()
     * }
     * </pre>
     *
     * @param x1 the X coordinate of the first point
     * @param y1 the Y coordinate of the first point
     * @param x2 the X coordinate of the second point
     * @param y2 the Y coordinate of the second point
     * @return the Manhattan distance between the two points
     */
    public double manhattan(double x1, double y1, double x2, double y2) {
        return Math.abs(x2 - x1) + Math.abs(y2 - y1);
    }

    /**
     * Maps a value from one range to another range linearly.
     * <p>
     * Performs linear interpolation to transform a value from an input range to an output range. The relationship is:
     * 
     * <pre>
     * output = outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin)
     * </pre>
     * <p>
     * <b>Common Use Cases:</b>
     * <ul>
     * <li>Converting noise values [-1, 1] to palette indices [0, N]</li>
     * <li>Scaling coordinates for different frequencies</li>
     * <li>Creating gradients between colors/blocks</li>
     * <li>Normalizing arbitrary ranges to [0, 1]</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Map Perlin noise [-1, 1] to palette indices
     * local noise_val = noise.perlin(x * 0.1, z * 0.1)
     * local index = util.map(noise_val, -1, 1, 0, palette.size() - 1)
     * return math.floor(index)
     * 
     * -- Gradient based on distance
     * local dist = util.distance(relX, relZ, 0, 0)
     * local gradient = util.map(dist, 0, 20, 0, 1)
     * gradient = util.clamp(gradient, 0, 1)
     * return math.floor(gradient * (palette.size() - 1))
     * 
     * -- Scale coordinates for different patterns
     * local scaled_x = util.map(x, 0, 100, 0, 1)
     * }
     * </pre>
     * <p>
     * <b>Note:</b> This function does not clamp the output. If {@code value} is outside the input range, the output
     * will be outside the output range proportionally. Use {@link #clamp(double, double, double)} if you need bounded
     * output.
     *
     * @param value  the value to map
     * @param inMin  the minimum of the input range
     * @param inMax  the maximum of the input range
     * @param outMin the minimum of the output range
     * @param outMax the maximum of the output range
     * @return the mapped value in the output range
     * @throws ArithmeticException if inMin equals inMax (division by zero)
     */
    public double map(double value, double inMin, double inMax, double outMin, double outMax) {
        return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
    }

    /**
     * Clamps a value to be within a specified range.
     * <p>
     * Ensures the value is never less than {@code min} or greater than {@code max}.
     * <ul>
     * <li>If {@code value < min}, returns {@code min}</li>
     * <li>If {@code value > max}, returns {@code max}</li>
     * <li>Otherwise, returns {@code value} unchanged</li>
     * </ul>
     * <p>
     * <b>Use Cases:</b>
     * <ul>
     * <li>Preventing index out of bounds errors</li>
     * <li>Ensuring values stay within valid ranges</li>
     * <li>Creating plateaus in gradients</li>
     * <li>Normalizing overflow values</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Safely map noise to palette index
     * local noise_val = noise.perlin(x, z)
     * local index = util.map(noise_val, -1, 1, 0, palette.size() - 1)
     * index = util.clamp(index, 0, palette.size() - 1)
     * return math.floor(index)
     * 
     * -- Create distance-based gradient with plateau
     * local dist = util.distance(relX, relZ, 0, 0)
     * local gradient = util.clamp(dist / 20, 0, 1)
     * 
     * -- Limit height variation
     * local height = noise.perlin(x, z) * 10
     * height = util.clamp(height, -5, 5)
     * }
     * </pre>
     *
     * @param value the value to clamp
     * @param min   the minimum allowed value
     * @param max   the maximum allowed value
     * @return the clamped value in the range [min, max]
     */
    public double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
