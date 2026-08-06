package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for ScriptEnginePool. Tests pooling behavior, thread safety, and concurrent access.
 */
public class ScriptEnginePoolTest {

    private ScriptEnginePool pool;

    @Before
    public void setUp() {
        pool = ScriptEnginePool.getInstance();
        pool.clear(); // Clear pool before each test
    }

    @After
    public void tearDown() {
        pool.clear(); // Clean up after each test
    }

    // ===== Basic Pool Tests =====

    @Test
    public void testAcquireReturnsEngine() {
        ScriptEngine engine = pool.acquire();
        assertNotNull("Acquired engine should not be null", engine);
    }

    @Test
    public void testAcquireAndRelease() {
        ScriptEngine engine = pool.acquire();
        assertNotNull("Acquired engine should not be null", engine);

        pool.release(engine);
        // Engine should be back in pool - verify by acquiring again
        ScriptEngine engine2 = pool.acquire();
        assertNotNull("Second acquired engine should not be null", engine2);
    }

    @Test
    public void testReleaseNullEngine() {
        // Should not crash
        pool.release(null);
        assertTrue("Release of null should be safe", true);
    }

    @Test
    public void testPoolReusesEngines() {
        ScriptEngine engine1 = pool.acquire();
        long createdAt1 = engine1.getCreatedAt();

        pool.release(engine1);

        ScriptEngine engine2 = pool.acquire();
        long createdAt2 = engine2.getCreatedAt();

        assertEquals("Pool should reuse engine (same creation timestamp)", createdAt1, createdAt2);
    }

    @Test
    public void testMaxPoolSize() {
        int maxSize = pool.getMaxPoolSize();
        assertTrue("Max pool size should be positive", maxSize > 0);
        assertTrue(
                "Max pool size should be reasonable (≤ CPU count)",
                maxSize <= Runtime.getRuntime().availableProcessors());
    }

    // ===== Pool Capacity Tests =====

    @Test
    public void testPoolCreatesUpToMaxSize() {
        int maxSize = pool.getMaxPoolSize();
        List<ScriptEngine> engines = new ArrayList<>();

        // Acquire up to max size
        for (int i = 0; i < maxSize; i++) {
            engines.add(pool.acquire());
        }

        assertEquals("Should create engines up to max size", maxSize, pool.getTotalEnginesCreated());

        // Clean up
        for (ScriptEngine engine : engines) {
            pool.release(engine);
        }
    }

    @Test
    public void testPoolCreatesTemporaryWhenExhausted() {
        int maxSize = pool.getMaxPoolSize();
        List<ScriptEngine> engines = new ArrayList<>();

        // Acquire more than max size
        for (int i = 0; i < maxSize + 2; i++) {
            engines.add(pool.acquire());
        }

        // All should be non-null
        for (ScriptEngine engine : engines) {
            assertNotNull("Even temporary engines should be non-null", engine);
        }

        // Clean up
        for (ScriptEngine engine : engines) {
            pool.release(engine);
        }
    }

    // ===== Concurrency Tests =====

    @Test
    public void testConcurrentAcquire() throws Exception {
        int threadCount = 10;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        List<ScriptEngine> acquiredEngines = new ArrayList<>();
        AtomicInteger successCount = new AtomicInteger(0);

        // Create threads that all acquire at once
        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                try {
                    startLatch.await(); // Wait for signal to start
                    ScriptEngine engine = pool.acquire();
                    synchronized (acquiredEngines) {
                        acquiredEngines.add(engine);
                    }
                    if (engine != null) {
                        successCount.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            }).start();
        }

        startLatch.countDown(); // Start all threads
        doneLatch.await(); // Wait for all to finish

        assertEquals("All threads should acquire engine", threadCount, successCount.get());

        // Clean up
        synchronized (acquiredEngines) {
            for (ScriptEngine engine : acquiredEngines) {
                pool.release(engine);
            }
        }
    }

    @Test
    public void testConcurrentAcquireAndRelease() throws Exception {
        int threadCount = 20;
        int iterationsPerThread = 10;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        // Create threads that repeatedly acquire and release
        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < iterationsPerThread; j++) {
                        ScriptEngine engine = pool.acquire();
                        if (engine != null) {
                            successCount.incrementAndGet();
                        }
                        // Simulate some work
                        Thread.sleep(1);
                        pool.release(engine);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            }).start();
        }

        startLatch.countDown();
        doneLatch.await();

        assertEquals("All acquires should succeed", threadCount * iterationsPerThread, successCount.get());
    }

    // ===== Functional Tests =====

    @Test
    public void testAcquiredEngineIsUsable() throws Exception {
        ScriptEngine engine = pool.acquire();

        try {
            // Compile and execute a simple script
            String script = "function pattern() return 42 end; return pattern";
            CompiledScript compiled = engine.compile(script, "test.lua");
            int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);

            assertEquals("Engine from pool should work correctly", 42, result);
        } finally {
            pool.release(engine);
        }
    }

    @Test
    public void testEngineStateIsolation() throws Exception {
        ScriptEngine engine1 = pool.acquire();
        ScriptEngine engine2 = pool.acquire();

        try {
            // Compile different scripts on different engines
            String script1 = "function pattern() return 1 end; return pattern";
            String script2 = "function pattern() return 2 end; return pattern";

            CompiledScript compiled1 = engine1.compile(script1, "test1.lua");
            CompiledScript compiled2 = engine2.compile(script2, "test2.lua");

            int result1 = engine1.executePattern(compiled1, 0, 0, 0, 0, 0, 0, null, 0);
            int result2 = engine2.executePattern(compiled2, 0, 0, 0, 0, 0, 0, null, 0);

            assertEquals("First engine should return 1", 1, result1);
            assertEquals("Second engine should return 2", 2, result2);
        } finally {
            pool.release(engine1);
            pool.release(engine2);
        }
    }

    @Test
    public void testTypicalUsagePattern() throws Exception {
        // Simulate typical usage with acquire-try-finally-release pattern
        ScriptEngine engine = pool.acquire();
        try {
            String script = "function pattern(x, y, z)\n" + "    return (x + y + z) % 5\n" + "end\n" + "return pattern";

            CompiledScript compiled = engine.compile(script, "pattern.lua");

            // Execute multiple times
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    int result = engine.executePattern(compiled, x, 0, z, 0, 0, 0, null, 0);
                    assertTrue("Result should be 0-4", result >= 0 && result < 5);
                }
            }
        } finally {
            pool.release(engine);
        }
    }

    // ===== Edge Cases =====

    @Test
    public void testReleaseMultipleTimes() {
        ScriptEngine engine = pool.acquire();
        pool.release(engine);
        pool.release(engine); // Release same engine again

        // Should not cause issues, though engine may be in pool multiple times
        // This is an edge case but shouldn't crash
        assertTrue("Multiple releases should not crash", true);
    }

    @Test
    public void testPoolAfterClear() {
        ScriptEngine engine1 = pool.acquire();
        pool.release(engine1);

        int poolSizeBefore = pool.getCurrentPoolSize();
        pool.clear();
        int poolSizeAfter = pool.getCurrentPoolSize();

        assertEquals("Pool should be empty after clear", 0, poolSizeAfter);

        ScriptEngine engine2 = pool.acquire();
        assertNotNull("Should be able to acquire after clear", engine2);

        pool.release(engine2);
    }
}
