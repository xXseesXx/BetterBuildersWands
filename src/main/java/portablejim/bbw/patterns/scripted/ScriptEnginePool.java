package portablejim.bbw.patterns.scripted;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe pool of ScriptEngine instances. Provides efficient reuse of engines across multiple threads.
 * 
 * Usage pattern:
 * 
 * <pre>
 * ScriptEngine engine = ScriptEnginePool.getInstance().acquire();
 * try {
 *     // Use engine
 *     engine.executePattern(...);
 * } finally {
 *     ScriptEnginePool.getInstance().release(engine);
 * }
 * </pre>
 */
public class ScriptEnginePool {

    private static final ScriptEnginePool INSTANCE = new ScriptEnginePool();

    private final ConcurrentLinkedQueue<ScriptEngine> pool;
    private final int maxPoolSize;
    private final AtomicInteger currentSize;

    /**
     * Create the pool. Private to enforce singleton pattern.
     */
    private ScriptEnginePool() {
        this.pool = new ConcurrentLinkedQueue<>();
        // Pool size based on available processors
        // Each engine has some overhead, so we limit based on CPU count
        this.maxPoolSize = Runtime.getRuntime().availableProcessors();
        this.currentSize = new AtomicInteger(0);
    }

    /**
     * Get the singleton instance of the pool.
     * 
     * @return The script engine pool
     */
    public static ScriptEnginePool getInstance() {
        return INSTANCE;
    }

    /**
     * Acquire a script engine from the pool. If the pool is empty and not at capacity, creates a new engine. If the
     * pool is exhausted, creates a temporary engine that won't be pooled.
     * 
     * @return A script engine ready for use
     */
    public ScriptEngine acquire() {
        ScriptEngine engine = pool.poll();

        if (engine == null && currentSize.get() < maxPoolSize) {
            // Pool is empty but we can create more engines
            if (currentSize.incrementAndGet() <= maxPoolSize) {
                engine = new ScriptEngine();
            } else {
                // Race condition: another thread created one just before us
                currentSize.decrementAndGet();
                engine = pool.poll();
            }
        }

        if (engine == null) {
            // Pool is exhausted, create a temporary engine
            // This engine will not be returned to the pool
            engine = new ScriptEngine();
        }

        return engine;
    }

    /**
     * Release a script engine back to the pool. The engine should not be used after being released.
     * 
     * @param engine The engine to release
     */
    public void release(ScriptEngine engine) {
        if (engine == null) {
            return;
        }

        // Only pool if we're within capacity
        // Temporary engines (created when pool was exhausted) are discarded
        if (currentSize.get() <= maxPoolSize) {
            pool.offer(engine);
        }
    }

    /**
     * Get the maximum pool size.
     * 
     * @return Maximum number of engines that will be pooled
     */
    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    /**
     * Get the current number of engines in the pool. This is an estimate and may not be accurate under concurrent
     * access.
     * 
     * @return Current pool size
     */
    public int getCurrentPoolSize() {
        return pool.size();
    }

    /**
     * Get the total number of engines created. This includes both pooled and temporary engines.
     * 
     * @return Total engines created
     */
    public int getTotalEnginesCreated() {
        return currentSize.get();
    }

    /**
     * Clear the pool and reset counters. Should only be used for testing or shutdown.
     */
    public void clear() {
        pool.clear();
        currentSize.set(0);
    }
}
