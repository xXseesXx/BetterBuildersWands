package portablejim.bbw.patterns.scripted.api;

import portablejim.bbw.utils.noise.PerlinNoise;
import portablejim.bbw.utils.noise.SimplexNoise;
import portablejim.bbw.utils.noise.VoronoiNoise;

/**
 * Noise API for scripted patterns.
 * <p>
 * Provides access to various noise generation functions from Lua scripts, including Perlin noise, Simplex noise,
 * Voronoi/Worley noise, and fractal noise variants like FBM, ridged multifractal, and turbulence.
 * <p>
 * <b>Available in Lua as:</b> {@code noise}
 * <p>
 * <b>Design Principles:</b>
 * <ul>
 * <li>Deterministic: same seed produces identical output</li>
 * <li>High quality: uses industry-standard noise algorithms</li>
 * <li>Performant: optimized implementations suitable for real-time use</li>
 * <li>Natural: produces smooth, organic-looking patterns</li>
 * </ul>
 * <p>
 * <b>Example Usage:</b>
 * 
 * <pre>
 * {@code
 * -- Simple Perlin noise pattern
 * local value = noise.perlin(x * 0.1, z * 0.1)
 * if value > 0.3 then
 *     return 0  -- Stone
 * else
 *     return 1  -- Cobblestone
 * end
 * 
 * -- Fractal Brownian Motion for natural terrain
 * local terrain = noise.fbm(x * 0.05, z * 0.05, 4)
 * return util.map(terrain, -1, 1, 0, palette.size() - 1)
 * 
 * -- Voronoi cells for organic patterns
 * local cellId = noise.voronoi(x * 0.1, z * 0.1)
 * return cellId % palette.size()
 * }
 * </pre>
 *
 * @since 1.0.0
 */
public class NoiseAPI {

    private final PerlinNoise perlin;
    private final SimplexNoise simplex;
    private final VoronoiNoise voronoi;

    /**
     * Creates a new NoiseAPI with the specified seed.
     * <p>
     * All noise functions are seeded to produce deterministic output. The same seed will always produce the same noise
     * pattern.
     *
     * @param seed the random seed for all noise functions
     */
    public NoiseAPI(long seed) {
        this.perlin = new PerlinNoise(seed);
        this.simplex = new SimplexNoise(seed);
        this.voronoi = new VoronoiNoise(seed);
    }

    /**
     * Generates 2D Perlin noise at the specified coordinates.
     * <p>
     * Perlin noise produces smooth, natural-looking patterns with gradual transitions. It's ideal for terrain
     * generation, texture synthesis, and organic patterns.
     * <p>
     * <b>Characteristics:</b>
     * <ul>
     * <li>Smooth: values change gradually between adjacent coordinates</li>
     * <li>Continuous: no sharp discontinuities</li>
     * <li>Natural: resembles natural phenomena like clouds, terrain</li>
     * <li>Isotropic: no directional bias</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Stone variation pattern
     * local value = noise.perlin(x * 0.05, z * 0.05)
     * if value > 0.3 then
     *     return 0  -- Stone
     * elseif value > 0 then
     *     return 1  -- Cobblestone
     * else
     *     return 2  -- Andesite
     * end
     * 
     * -- Scaling coordinates changes frequency
     * local coarse = noise.perlin(x * 0.01, z * 0.01)  -- Large features
     * local fine = noise.perlin(x * 0.5, z * 0.5)      -- Small details
     * }
     * </pre>
     * <p>
     * <b>Tips:</b>
     * <ul>
     * <li>Multiply coordinates by small values (0.01-0.1) for large features</li>
     * <li>Multiply by large values (0.5-2.0) for fine details</li>
     * <li>Combine multiple frequencies for richer patterns</li>
     * </ul>
     *
     * @param x the X coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return noise value in the range [-1.0, 1.0]
     */
    public double perlin(double x, double z) {
        return perlin.noise(x, z);
    }

    /**
     * Generates 3D Perlin noise at the specified coordinates.
     * <p>
     * 3D noise extends the smoothness of 2D Perlin noise into three dimensions. Useful for volumetric effects, animated
     * 2D patterns (using the third dimension as time), and 3D structures like ore veins or caves.
     * <p>
     * <b>Use Cases:</b>
     * <ul>
     * <li>3D ore vein generation</li>
     * <li>Volumetric patterns</li>
     * <li>Animated 2D noise (third axis = time)</li>
     * <li>Complex multilayered patterns</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- 3D ore veins
     * local vein1 = noise.perlin3d(x * 0.08, y * 0.08, z * 0.08)
     * local vein2 = noise.perlin3d(x * 0.05, y * 0.05, z * 0.05)
     * 
     * if vein1 > 0.6 and vein2 > 0.4 then
     *     return 1  -- Ore
     * else
     *     return 0  -- Stone
     * end
     * 
     * -- Layered pattern using Y as variation
     * local pattern = noise.perlin3d(x * 0.1, y * 0.02, z * 0.1)
     * return util.map(pattern, -1, 1, 0, palette.size() - 1)
     * }
     * </pre>
     *
     * @param x the X coordinate in noise space
     * @param y the Y coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return noise value in the range [-1.0, 1.0]
     */
    public double perlin3d(double x, double y, double z) {
        return perlin.noise(x, y, z);
    }

    /**
     * Generates 2D Simplex noise at the specified coordinates.
     * <p>
     * Simplex noise is similar to Perlin noise but has fewer directional artifacts and better computational complexity.
     * It's preferred for patterns where directional bias would be noticeable.
     * <p>
     * <b>Advantages over Perlin:</b>
     * <ul>
     * <li>Faster computation</li>
     * <li>Less directional artifacts</li>
     * <li>More visually uniform</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Natural stone pattern
     * local value = noise.simplex(x * 0.1, z * 0.1)
     * return math.floor(util.map(value, -1, 1, 0, palette.size()))
     * 
     * -- Combine with Perlin for complex patterns
     * local base = noise.perlin(x * 0.05, z * 0.05)
     * local detail = noise.simplex(x * 0.2, z * 0.2)
     * local combined = base * 0.7 + detail * 0.3
     * }
     * </pre>
     *
     * @param x the X coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return noise value in the approximate range [-1.0, 1.0]
     */
    public double simplex(double x, double z) {
        return simplex.noise(x, z);
    }

    /**
     * Generates 3D Simplex noise at the specified coordinates.
     * <p>
     * 3D Simplex noise combines the benefits of Simplex noise with three-dimensional variation. Particularly useful for
     * volumetric patterns and animations.
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Complex 3D structure
     * local structure = noise.simplex3d(x * 0.1, y * 0.1, z * 0.1)
     * if structure > 0.5 then
     *     return 0
     * else
     *     return 1
     * end
     * }
     * </pre>
     *
     * @param x the X coordinate in noise space
     * @param y the Y coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return noise value in the approximate range [-1.0, 1.0]
     */
    public double simplex3d(double x, double y, double z) {
        return simplex.noise(x, y, z);
    }

    /**
     * Generates Fractal Brownian Motion (FBM) noise.
     * <p>
     * FBM combines multiple octaves of Perlin noise at different frequencies and amplitudes to create natural-looking,
     * detailed patterns. Each octave adds finer detail to the pattern.
     * <p>
     * <b>How it works:</b>
     * <ol>
     * <li>Start with base frequency and amplitude</li>
     * <li>For each octave:
     * <ul>
     * <li>Sample noise at current frequency</li>
     * <li>Multiply by current amplitude</li>
     * <li>Add to result</li>
     * <li>Double frequency, halve amplitude</li>
     * </ul>
     * </li>
     * <li>Normalize result</li>
     * </ol>
     * <p>
     * <b>Octave Guidelines:</b>
     * <ul>
     * <li>1-2: Simple patterns, subtle variation</li>
     * <li>3-4: Natural terrain, good detail (recommended)</li>
     * <li>5-6: Complex patterns, lots of detail</li>
     * <li>7-8: Maximum detail (slower performance)</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Natural terrain with 4 octaves
     * local terrain = noise.fbm(x * 0.05, z * 0.05, 4)
     * 
     * -- Map to palette indices
     * local index = util.map(terrain, -1, 1, 0, palette.size() - 1)
     * return math.floor(util.clamp(index, 0, palette.size() - 1))
     * 
     * -- Highly detailed pattern
     * local detail = noise.fbm(x * 0.1, z * 0.1, 6)
     * if detail > 0.2 then
     *     return 0
     * elseif detail > -0.2 then
     *     return 1
     * else
     *     return 2
     * end
     * }
     * </pre>
     * <p>
     * <b>Note:</b> More octaves = slower computation. Use 3-4 octaves for most patterns; only use 7-8 when extra detail
     * is absolutely necessary.
     *
     * @param x       the X coordinate in noise space
     * @param z       the Z coordinate in noise space
     * @param octaves number of noise layers (1-8, clamped internally)
     * @return noise value in the range [-1.0, 1.0]
     */
    public double fbm(double x, double z, int octaves) {
        // Clamp octaves to valid range
        octaves = Math.max(1, Math.min(8, octaves));

        double result = 0;
        double amplitude = 1;
        double frequency = 1;
        double maxValue = 0;

        for (int i = 0; i < octaves; i++) {
            result += perlin.noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }

        // Normalize to [-1, 1] range
        return result / maxValue;
    }

    /**
     * Generates ridged multifractal noise.
     * <p>
     * Ridged noise inverts and sharpens the peaks of standard noise, creating ridge-like patterns. Excellent for
     * mountain ridges, veins, cracks, and sharp natural features.
     * <p>
     * <b>Characteristics:</b>
     * <ul>
     * <li>Sharp ridges and valleys</li>
     * <li>Higher contrast than FBM</li>
     * <li>Natural-looking elevation features</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Mountain ridges
     * local ridges = noise.ridged(x * 0.05, z * 0.05, 4)
     * if ridges > 0.7 then
     *     return 0  -- Mountain top
     * elseif ridges > 0.4 then
     *     return 1  -- Middle elevation
     * else
     *     return 2  -- Valley
     * end
     * 
     * -- Ore veins
     * local vein = noise.ridged(x * 0.1, z * 0.1, 3)
     * if vein > 0.8 then
     *     return 1  -- Ore
     * else
     *     return 0  -- Stone
     * end
     * }
     * </pre>
     *
     * @param x       the X coordinate in noise space
     * @param z       the Z coordinate in noise space
     * @param octaves number of noise layers (1-8, clamped internally)
     * @return noise value in the range [0.0, 1.0]
     */
    public double ridged(double x, double z, int octaves) {
        octaves = Math.max(1, Math.min(8, octaves));

        double result = 0;
        double amplitude = 1;
        double frequency = 1;
        double maxValue = 0;

        for (int i = 0; i < octaves; i++) {
            // Invert and sharpen the noise
            double signal = Math.abs(perlin.noise(x * frequency, z * frequency));
            signal = 1.0 - signal;
            signal = signal * signal; // Square for sharper ridges

            result += signal * amplitude;
            maxValue += amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }

        return result / maxValue;
    }

    /**
     * Generates turbulence noise.
     * <p>
     * Turbulence uses the absolute value of multiple noise octaves to create chaotic, swirling patterns. Perfect for
     * organic textures like marble, wood grain, or turbulent fluids.
     * <p>
     * <b>Characteristics:</b>
     * <ul>
     * <li>Chaotic and organic</li>
     * <li>Swirling patterns</li>
     * <li>High frequency variation</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Marble pattern
     * local turb = noise.turbulence(x * 0.1, z * 0.1, 4)
     * local marble = math.sin(x * 0.1 + turb * 3)
     * return math.floor(util.map(marble, -1, 1, 0, palette.size() - 1))
     * 
     * -- Organic scattered pattern
     * local chaos = noise.turbulence(x * 0.2, z * 0.2, 3)
     * if chaos > 0.6 then
     *     return 1
     * else
     *     return 0
     * end
     * }
     * </pre>
     *
     * @param x       the X coordinate in noise space
     * @param z       the Z coordinate in noise space
     * @param octaves number of noise layers (1-8, clamped internally)
     * @return noise value in the range [0.0, ~2.0] (not strictly bounded)
     */
    public double turbulence(double x, double z, int octaves) {
        octaves = Math.max(1, Math.min(8, octaves));

        double result = 0;
        double amplitude = 1;
        double frequency = 1;

        for (int i = 0; i < octaves; i++) {
            result += Math.abs(perlin.noise(x * frequency, z * frequency)) * amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }

        return result;
    }

    /**
     * Gets the unique ID of the nearest Voronoi cell.
     * <p>
     * Voronoi noise divides space into cells, where each cell contains all points closest to a specific feature point.
     * Points in the same cell return the same ID, creating distinct regions.
     * <p>
     * <b>Use Cases:</b>
     * <ul>
     * <li>Cellular patterns (dragon scales, tiles)</li>
     * <li>Region-based variation</li>
     * <li>Organic cell structures</li>
     * <li>Stained glass patterns</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Simple cellular pattern
     * local cellId = noise.voronoi(x * 0.1, z * 0.1)
     * return cellId % palette.size()
     * 
     * -- Colored cells based on cell ID
     * local cellId = noise.voronoi(x * 0.2, z * 0.2)
     * local hash = util.hash(cellId, 0)
     * return math.abs(hash) % palette.size()
     * 
     * -- Combine with distance for borders
     * local cellId = noise.voronoi(x * 0.15, z * 0.15)
     * local dist = noise.worley(x * 0.15, z * 0.15)
     * 
     * if dist < 0.1 then
     *     return 1  -- Cell border
     * else
     *     return cellId % (palette.size() - 1)  -- Cell interior
     * end
     * }
     * </pre>
     * <p>
     * <b>Note:</b> Cell IDs are deterministic but not sequential. Use modulo or hashing to map IDs to your desired
     * range.
     *
     * @param x the X coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return unique cell ID (positive integer)
     */
    public int voronoi(double x, double z) {
        return voronoi.getCellId(x, z);
    }

    /**
     * Gets the normalized distance to the nearest Voronoi feature point.
     * <p>
     * Worley noise (also called cellular noise) returns the distance from each point to the nearest cell center. This
     * creates organic cellular patterns with visible cell boundaries.
     * <p>
     * <b>Use Cases:</b>
     * <ul>
     * <li>Cell boundaries and outlines</li>
     * <li>Cracked earth/stone patterns</li>
     * <li>Organic textures</li>
     * <li>Distance-based effects</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * 
     * <pre>
     * {@code
     * -- Cell outline pattern
     * local dist = noise.worley(x * 0.1, z * 0.1)
     * if dist < 0.1 then
     *     return 1  -- Cell border
     * else
     *     return 0  -- Cell interior
     * end
     * 
     * -- Cracked stone
     * local dist = noise.worley(x * 0.15, z * 0.15)
     * if dist < 0.05 then
     *     return 2  -- Crack
     * elseif dist < 0.3 then
     *     return 1  -- Near crack
     * else
     *     return 0  -- Solid stone
     * end
     * 
     * -- Gradient from cell centers
     * local dist = noise.worley(x * 0.2, z * 0.2)
     * local index = util.map(dist, 0, 1, 0, palette.size() - 1)
     * return math.floor(util.clamp(index, 0, palette.size() - 1))
     * }
     * </pre>
     *
     * @param x the X coordinate in noise space
     * @param z the Z coordinate in noise space
     * @return normalized distance in the approximate range [0.0, 1.0]
     */
    public double worley(double x, double z) {
        return voronoi.getDistance(x, z);
    }
}
