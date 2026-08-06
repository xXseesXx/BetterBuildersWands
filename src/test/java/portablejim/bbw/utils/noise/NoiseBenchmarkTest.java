package portablejim.bbw.utils.noise;

import static org.junit.Assert.*;

import org.junit.Test;

/**
 * Performance benchmark tests for noise functions. Validates that noise functions meet performance requirements.
 */
public class NoiseBenchmarkTest {

    private static final long TEST_SEED = 12345L;
    private static final int WARMUP_ITERATIONS = 10000;
    private static final int BENCHMARK_ITERATIONS = 100000;

    // Performance targets from requirements
    private static final double PERLIN_2D_TARGET_NS = 100.0;
    private static final double PERLIN_3D_TARGET_NS = 200.0;
    private static final double SIMPLEX_2D_TARGET_NS = 80.0;
    private static final double VORONOI_TARGET_NS = 500.0;
    private static final double FBM_4OCT_TARGET_NS = 400.0;

    // Allow some margin for slower systems
    private static final double ACCEPTABLE_MULTIPLIER = 5.0;

    @Test
    public void benchmarkPerlin2D() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Perlin 2D: " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Perlin 2D too slow: " + nsPerCall + " ns/call",
                nsPerCall < PERLIN_2D_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkPerlin3D() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.2, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.2, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Perlin 3D: " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Perlin 3D too slow: " + nsPerCall + " ns/call",
                nsPerCall < PERLIN_3D_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkSimplex2D() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Simplex 2D: " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Simplex 2D too slow: " + nsPerCall + " ns/call",
                nsPerCall < SIMPLEX_2D_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkSimplex3D() {
        SimplexNoise noise = new SimplexNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.2, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.noise(i * 0.1, i * 0.2, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Simplex 3D: " + String.format("%.2f", nsPerCall) + " ns/call");

        // 3D simplex is typically slower than 2D
        assertTrue(
                "Simplex 3D too slow: " + nsPerCall + " ns/call",
                nsPerCall < PERLIN_3D_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkVoronoiDistance() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.getDistance(i * 0.1, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.getDistance(i * 0.1, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Voronoi Distance: " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Voronoi too slow: " + nsPerCall + " ns/call",
                nsPerCall < VORONOI_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkVoronoiCellId() {
        VoronoiNoise noise = new VoronoiNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            noise.getCellId(i * 0.1, i * 0.1);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            noise.getCellId(i * 0.1, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Voronoi Cell ID: " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Voronoi Cell ID too slow: " + nsPerCall + " ns/call",
                nsPerCall < VORONOI_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkFBM4Octaves() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            FractalNoise.fbm(noise, i * 0.1, i * 0.1, 4);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            FractalNoise.fbm(noise, i * 0.1, i * 0.1, 4);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("FBM (4 octaves): " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue("FBM too slow: " + nsPerCall + " ns/call", nsPerCall < FBM_4OCT_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkRidged4Octaves() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            FractalNoise.ridged(noise, i * 0.1, i * 0.1, 4);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            FractalNoise.ridged(noise, i * 0.1, i * 0.1, 4);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Ridged (4 octaves): " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Ridged too slow: " + nsPerCall + " ns/call",
                nsPerCall < FBM_4OCT_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkTurbulence4Octaves() {
        PerlinNoise noise = new PerlinNoise(TEST_SEED);

        // Warmup
        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            FractalNoise.turbulence(noise, i * 0.1, i * 0.1, 4);
        }

        // Benchmark
        long start = System.nanoTime();
        for (int i = 0; i < BENCHMARK_ITERATIONS; i++) {
            FractalNoise.turbulence(noise, i * 0.1, i * 0.1, 4);
        }
        long elapsed = System.nanoTime() - start;

        double nsPerCall = (double) elapsed / BENCHMARK_ITERATIONS;
        System.out.println("Turbulence (4 octaves): " + String.format("%.2f", nsPerCall) + " ns/call");

        assertTrue(
                "Turbulence too slow: " + nsPerCall + " ns/call",
                nsPerCall < FBM_4OCT_TARGET_NS * ACCEPTABLE_MULTIPLIER);
    }

    @Test
    public void benchmarkComparison() {
        System.out.println("\n=== Noise Performance Comparison ===");

        PerlinNoise perlin = new PerlinNoise(TEST_SEED);
        SimplexNoise simplex = new SimplexNoise(TEST_SEED);

        // Quick comparison (fewer iterations for faster test)
        int iterations = 10000;

        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            perlin.noise(i * 0.1, i * 0.1);
        }
        long perlinTime = System.nanoTime() - start;

        start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            simplex.noise(i * 0.1, i * 0.1);
        }
        long simplexTime = System.nanoTime() - start;

        System.out.println("Perlin  2D: " + (perlinTime / iterations) + " ns/call");
        System.out.println("Simplex 2D: " + (simplexTime / iterations) + " ns/call");

        if (simplexTime < perlinTime) {
            System.out.println("Simplex is faster by " + ((perlinTime - simplexTime) * 100 / perlinTime) + "%");
        } else {
            System.out.println("Perlin is faster by " + ((simplexTime - perlinTime) * 100 / simplexTime) + "%");
        }
    }
}
