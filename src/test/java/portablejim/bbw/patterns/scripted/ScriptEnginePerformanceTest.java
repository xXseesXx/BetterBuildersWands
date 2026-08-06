package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

/**
 * Performance tests for ScriptEngine. Verifies that compilation and execution meet performance requirements.
 * 
 * Requirements: - Compilation: <50ms per script - Execution: <0.1ms per call
 */
public class ScriptEnginePerformanceTest {

    private ScriptEngine engine;

    @Before
    public void setUp() {
        engine = new ScriptEngine();
    }

    // ===== Compilation Performance Tests =====

    @Test
    public void testCompilationSpeed() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        long start = System.currentTimeMillis();
        engine.compile(script, "test.lua");
        long elapsed = System.currentTimeMillis() - start;

        System.out.println("Simple compilation time: " + elapsed + "ms");
        assertTrue("Compilation should be <50ms, was " + elapsed + "ms", elapsed < 50);
    }

    @Test
    public void testComplexScriptCompilationSpeed() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    local result = 0\n"
                + "    for i = 0, 10 do\n"
                + "        result = result + math.sin(x + i) * math.cos(z + i)\n"
                + "    end\n"
                + "    return math.floor(result * 5)\n"
                + "end\n"
                + "return pattern";

        long start = System.currentTimeMillis();
        engine.compile(script, "complex.lua");
        long elapsed = System.currentTimeMillis() - start;

        System.out.println("Complex compilation time: " + elapsed + "ms");
        assertTrue("Complex script compilation should be <50ms, was " + elapsed + "ms", elapsed < 50);
    }

    @Test
    public void testMultipleCompilations() throws Exception {
        String script = "function pattern() return 0 end; return pattern";
        int iterations = 10;

        long start = System.currentTimeMillis();
        for (int i = 0; i < iterations; i++) {
            engine.compile(script, "test_" + i + ".lua");
        }
        long elapsed = System.currentTimeMillis() - start;
        double avgTime = (double) elapsed / iterations;

        System.out.println(
                "Average compilation time over " + iterations + " runs: " + String.format("%.2f", avgTime) + "ms");
        assertTrue("Average compilation should be <50ms, was " + String.format("%.2f", avgTime) + "ms", avgTime < 50);
    }

    // ===== Execution Performance Tests =====

    @Test
    public void testExecutionSpeed() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");

        // Warmup
        for (int i = 0; i < 1000; i++) {
            engine.executePattern(compiled, i, 0, 0, 0, 0, 0, null, 0);
        }

        // Measure
        int iterations = 10000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            engine.executePattern(compiled, i, 0, 0, 0, 0, 0, null, 0);
        }
        long elapsed = System.nanoTime() - start;

        double msPerCall = (elapsed / 1_000_000.0) / iterations;
        System.out.println(
                "Execution time per call: " + String.format("%.4f", msPerCall) + "ms (" + iterations + " iterations)");
        assertTrue(
                "Execution should be <0.1ms per call, was " + String.format("%.4f", msPerCall) + "ms",
                msPerCall < 0.1);
    }

    @Test
    public void testComplexExecutionSpeed() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return math.floor(math.sin(x * 0.1) * math.cos(z * 0.1) * 5)\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "complex.lua");

        // Warmup
        for (int i = 0; i < 1000; i++) {
            engine.executePattern(compiled, i, 0, 0, 0, 0, 0, null, 0);
        }

        // Measure
        int iterations = 10000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            engine.executePattern(compiled, i, 0, i, 0, 0, 0, null, 0);
        }
        long elapsed = System.nanoTime() - start;

        double msPerCall = (elapsed / 1_000_000.0) / iterations;
        System.out.println(
                "Complex execution time per call: " + String.format("%.4f", msPerCall)
                        + "ms ("
                        + iterations
                        + " iterations)");
        assertTrue(
                "Complex execution should be <0.1ms per call, was " + String.format("%.4f", msPerCall) + "ms",
                msPerCall < 0.1);
    }

    @Test
    public void testExecutionWithManyParameters() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return (x + y + z + relX + relY + relZ + seed) % 10\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "params.lua");

        // Warmup
        for (int i = 0; i < 1000; i++) {
            engine.executePattern(compiled, i, i, i, i, i, i, null, i);
        }

        // Measure
        int iterations = 10000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            engine.executePattern(compiled, i, i, i, i % 10, i % 10, i % 10, null, i);
        }
        long elapsed = System.nanoTime() - start;

        double msPerCall = (elapsed / 1_000_000.0) / iterations;
        System.out.println(
                "Execution with parameters time per call: " + String.format("%.4f", msPerCall)
                        + "ms ("
                        + iterations
                        + " iterations)");
        assertTrue(
                "Execution with parameters should be <0.1ms per call, was " + String.format("%.4f", msPerCall) + "ms",
                msPerCall < 0.1);
    }

    // ===== Pattern Simulation Tests =====

    @Test
    public void testRealisticPatternPerformance() throws Exception {
        // Simulate a realistic pattern like checkerboard
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if (relX + relZ) % 2 == 0 then\n"
                + "        return 0\n"
                + "    else\n"
                + "        return 1\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "checkerboard.lua");

        // Simulate filling a 16x16 area (256 blocks)
        int size = 16;

        // Warmup
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                engine.executePattern(compiled, x, 0, z, x, 0, z, null, 0);
            }
        }

        // Measure
        long start = System.nanoTime();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                engine.executePattern(compiled, x, 0, z, x, 0, z, null, 0);
            }
        }
        long elapsed = System.nanoTime() - start;

        double totalMs = elapsed / 1_000_000.0;
        double msPerCall = totalMs / (size * size);

        System.out.println("Checkerboard pattern 16x16 total time: " + String.format("%.2f", totalMs) + "ms");
        System.out.println("Per-block time: " + String.format("%.4f", msPerCall) + "ms");
        assertTrue(
                "Per-block execution should be <0.1ms, was " + String.format("%.4f", msPerCall) + "ms",
                msPerCall < 0.1);
        assertTrue(
                "16x16 pattern should complete in <26ms (0.1ms * 256), was " + String.format("%.2f", totalMs) + "ms",
                totalMs < 26);
    }

    @Test
    public void testNoisePatternPerformance() throws Exception {
        // Simulate a noise-based pattern
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local value = math.sin(x * 0.1) * math.cos(z * 0.1)\n"
                + "    value = value + math.sin((x + seed) * 0.05) * 0.5\n"
                + "    value = (value + 2) * 2.5  -- Normalize to 0-10 range\n"
                + "    return math.floor(value)\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "noise.lua");

        // Warmup
        for (int i = 0; i < 1000; i++) {
            engine.executePattern(compiled, i, 0, i % 10, 0, 0, 0, null, 12345);
        }

        // Measure execution across varied coordinates
        int iterations = 5000;
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            int x = i % 100;
            int z = (i / 100) % 100;
            engine.executePattern(compiled, x, 64, z, x % 16, 0, z % 16, null, 12345);
        }
        long elapsed = System.nanoTime() - start;

        double msPerCall = (elapsed / 1_000_000.0) / iterations;
        System.out.println(
                "Noise pattern execution time per call: " + String.format("%.4f", msPerCall)
                        + "ms ("
                        + iterations
                        + " iterations)");
        assertTrue(
                "Noise pattern execution should be <0.1ms per call, was " + String.format("%.4f", msPerCall) + "ms",
                msPerCall < 0.1);
    }

    // ===== Pool Performance Tests =====

    @Test
    public void testPoolPerformance() throws Exception {
        ScriptEnginePool pool = ScriptEnginePool.getInstance();
        pool.clear();

        String script = "function pattern() return 0 end; return pattern";

        // Measure acquire/compile/execute/release cycle
        int iterations = 100;
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            ScriptEngine engine = pool.acquire();
            try {
                CompiledScript compiled = engine.compile(script, "test.lua");
                engine.executePattern(compiled, i, 0, 0, 0, 0, 0, null, 0);
            } finally {
                pool.release(engine);
            }
        }

        long elapsed = System.nanoTime() - start;
        double msPerCycle = (elapsed / 1_000_000.0) / iterations;

        System.out.println(
                "Pool acquire/compile/execute/release cycle: " + String.format("%.2f", msPerCycle) + "ms per cycle");
        assertTrue(
                "Pool cycle should be reasonable (<60ms including compilation), was "
                        + String.format("%.2f", msPerCycle)
                        + "ms",
                msPerCycle < 60);

        pool.clear();
    }
}
