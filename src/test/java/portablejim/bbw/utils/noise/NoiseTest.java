package portablejim.bbw.utils.noise;

import static org.junit.Assert.*;

import org.junit.Test;

/**
 * Comprehensive unit tests for all noise function implementations. Tests correctness, determinism, range validation,
 * and continuity.
 */
public class NoiseTest {

    private static final long TEST_SEED = 12345L;
    private static final double DELTA = 0.0001;

    // ==================== Perlin Noise Tests ====================

    @Test
    public void testPerlinRange2D() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100 - 50;
            double z = Math.random() * 100 - 50;
            double value = noise.noise(x, z);

            assertTrue("Perlin 2D out of range: " + value, value >= -1.0 && value <= 1.0);
        }
    }

    @Test
    public void testPerlinRange3D() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100 - 50;
            double y = Math.random() * 100 - 50;
            double z = Math.random() * 100 - 50;
            double value = noise.noise(x, y, z);

            assertTrue("Perlin 3D out of range: " + value, value >= -1.0 && value <= 1.0);
        }
    }

    @Test
    public void testPerlinDeterminism2D() {
        PerlinNoise noise1 = new PerlinNoise(TEST_SEED);
        PerlinNoise noise2 = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = i * 0.1;
            double z = i * 0.1;

            assertEquals("Perlin 2D not deterministic", noise1.noise(x, z), noise2.noise(x, z), DELTA);
        }
    }

    @Test
    public void testPerlinDeterminism3D() {
        PerlinNoise noise1 = new PerlinNoise(TEST_SEED);
        PerlinNoise noise2 = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = i * 0.1;
            double y = i * 0.2;
            double z = i * 0.1;

            assertEquals("Perlin 3D not deterministic", noise1.noise(x, y, z), noise2.noise(x, y, z), DELTA);
        }
    }

    @Test
    public void testPerlinDifferentSeeds() {
        PerlinNoise noise1 = new PerlinNoise(12345L);
        PerlinNoise noise2 = new PerlinNoise(54321L);

        // Test multiple points - at least one should be significantly different
        int differentCount = 0;
        for (int i = 0; i < 10; i++) {
            double x = i * 3.7;
            double z = i * 5.1;
            double value1 = noise1.noise(x, z);
            double value2 = noise2.noise(x, z);

            if (Math.abs(value1 - value2) > 0.01) {
                differentCount++;
            }
        }

        assertTrue("Different seeds should produce different values", differentCount >= 5);
    }

    @Test
    public void testPerlinContinuity() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Test that close points have similar values
        double value1 = noise.noise(10.0, 20.0);
        double value2 = noise.noise(10.001, 20.0);

        assertTrue("Perlin should be continuous", Math.abs(value1 - value2) < 0.01);
    }

    // ==================== Simplex Noise Tests ====================

    @Test
    public void testSimplexRange2D() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100 - 50;
            double z = Math.random() * 100 - 50;
            double value = noise.noise(x, z);

            assertTrue("Simplex 2D out of range: " + value, value >= -1.5 && value <= 1.5);
        }
    }

    @Test
    public void testSimplexRange3D() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100 - 50;
            double y = Math.random() * 100 - 50;
            double z = Math.random() * 100 - 50;
            double value = noise.noise(x, y, z);

            assertTrue("Simplex 3D out of range: " + value, value >= -1.5 && value <= 1.5);
        }
    }

    @Test
    public void testSimplexDeterminism2D() {
        SimplexNoise noise1 = new SimplexNoise(TEST_SEED);
        SimplexNoise noise2 = new SimplexNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = i * 0.1;
            double z = i * 0.1;

            assertEquals("Simplex 2D not deterministic", noise1.noise(x, z), noise2.noise(x, z), DELTA);
        }
    }

    @Test
    public void testSimplexDeterminism3D() {
        SimplexNoise noise1 = new SimplexNoise(TEST_SEED);
        SimplexNoise noise2 = new SimplexNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = i * 0.1;
            double y = i * 0.2;
            double z = i * 0.1;

            assertEquals("Simplex 3D not deterministic", noise1.noise(x, y, z), noise2.noise(x, y, z), DELTA);
        }
    }

    @Test
    public void testSimplexDifferentSeeds() {
        SimplexNoise noise1 = new SimplexNoise(12345L);
        SimplexNoise noise2 = new SimplexNoise(54321L);

        // Test multiple points - at least one should be significantly different
        int differentCount = 0;
        for (int i = 0; i < 10; i++) {
            double x = i * 3.7;
            double z = i * 5.1;
            double value1 = noise1.noise(x, z);
            double value2 = noise2.noise(x, z);

            if (Math.abs(value1 - value2) > 0.01) {
                differentCount++;
            }
        }

        assertTrue("Different seeds should produce different values", differentCount >= 5);
    }

    @Test
    public void testSimplexContinuity() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        double value1 = noise.noise(10.0, 20.0);
        double value2 = noise.noise(10.001, 20.0);

        assertTrue("Simplex should be continuous", Math.abs(value1 - value2) < 0.01);
    }

    // ==================== Voronoi Noise Tests ====================

    @Test
    public void testVoronoiDistanceRange() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double dist = noise.getDistance(x, z);

            assertTrue("Voronoi distance out of range: " + dist, dist >= 0.0 && dist <= 1.0);
        }
    }

    @Test
    public void testVoronoiCellConsistency() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        // Points very close together should be in the same cell
        int id1 = noise.getCellId(10.1, 5.1);
        int id2 = noise.getCellId(10.15, 5.1);

        assertEquals("Close points should share cell ID", id1, id2);
    }

    @Test
    public void testVoronoiDeterminism() {
        VoronoiNoise noise1 = new VoronoiNoise(TEST_SEED);
        VoronoiNoise noise2 = new VoronoiNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = i * 0.5;
            double z = i * 0.5;

            assertEquals(
                    "Voronoi distance not deterministic",
                    noise1.getDistance(x, z),
                    noise2.getDistance(x, z),
                    DELTA);
            assertEquals("Voronoi cell ID not deterministic", noise1.getCellId(x, z), noise2.getCellId(x, z));
        }
    }

    @Test
    public void testVoronoiSecondDistance() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;

            double dist1 = noise.getDistance(x, z);
            double dist2 = noise.getSecondDistance(x, z);

            assertTrue("Second distance should be >= first distance", dist2 >= dist1);
        }
    }

    @Test
    public void testVoronoiEdgeDistance() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        for (int i = 0; i < 100; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;

            double edge = noise.getEdgeDistance(x, z);

            assertTrue("Edge distance should be non-negative", edge >= 0.0);
        }
    }

    // ==================== Fractal Noise Tests ====================

    @Test
    public void testFBMPerlinRange() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = FractalNoise.fbm(noise, x, z, 4);

            assertTrue("FBM out of range: " + value, value >= -1.5 && value <= 1.5);
        }
    }

    @Test
    public void testFBMSimplexRange() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = FractalNoise.fbm(noise, x, z, 4);

            assertTrue("FBM Simplex out of range: " + value, value >= -1.5 && value <= 1.5);
        }
    }

    @Test
    public void testRidgedRange() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = FractalNoise.ridged(noise, x, z, 4);

            assertTrue("Ridged out of range: " + value, value >= 0.0 && value <= 2.0);
        }
    }

    @Test
    public void testTurbulenceRange() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = FractalNoise.turbulence(noise, x, z, 4);

            assertTrue("Turbulence out of range: " + value, value >= 0.0 && value <= 2.0);
        }
    }

    @Test
    public void testFractalOctavesClamping() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Should clamp to 8 octaves max
        double value1 = FractalNoise.fbm(noise, 10, 20, 8);
        double value2 = FractalNoise.fbm(noise, 10, 20, 100);

        assertEquals("Octaves should be clamped to 8", value1, value2, DELTA);
    }

    @Test
    public void testFractalDeterminism() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        double value1 = FractalNoise.fbm(noise, 10, 20, 4);
        double value2 = FractalNoise.fbm(noise, 10, 20, 4);

        assertEquals("Fractal should be deterministic", value1, value2, DELTA);
    }

    // ==================== Integration Tests ====================

    @Test
    public void testNoiseVariety() {
        PerlinNoise perlin = new PerlinNoise(TEST_SEED);
        SimplexNoise simplex = new SimplexNoise(TEST_SEED);

        // Perlin and Simplex should produce different values
        double perlinValue = perlin.noise(10, 20);
        double simplexValue = simplex.noise(10, 20);

        assertTrue("Perlin and Simplex should differ", Math.abs(perlinValue - simplexValue) > 0.01);
    }

    @Test
    public void testNegativeCoordinates() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Should handle negative coordinates correctly
        double value1 = noise.noise(-10, -20);
        double value2 = noise.noise(-10.5, -20.5);

        assertTrue("Should handle negative coords", value1 >= -1.0 && value1 <= 1.0);
        assertTrue("Should handle negative coords", value2 >= -1.0 && value2 <= 1.0);
        assertNotEquals("Should produce different values", value1, value2, DELTA);
    }

    @Test
    public void testZeroCoordinates() {
        PerlinNoise perlin = new PerlinNoise(TEST_SEED);
        SimplexNoise simplex = new SimplexNoise(TEST_SEED);
        VoronoiNoise voronoi = new VoronoiNoise(TEST_SEED);

        // Should handle zero coordinates without issues
        assertNotNull(perlin.noise(0, 0));
        assertNotNull(simplex.noise(0, 0));
        assertNotNull(voronoi.getDistance(0, 0));
    }
}
