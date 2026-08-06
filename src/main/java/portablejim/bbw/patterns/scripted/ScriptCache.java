package portablejim.bbw.patterns.scripted;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cache for compiled Lua scripts with automatic invalidation on file modification.
 * <p>
 * This cache provides:
 * <ul>
 * <li>Fast script loading by caching compiled bytecode</li>
 * <li>Automatic invalidation when source files are modified</li>
 * <li>Configurable cache size limits with LRU eviction</li>
 * <li>Thread-safe concurrent access</li>
 * </ul>
 * <p>
 * Cache entries are validated by comparing file modification timestamps. If a cached script's source file has been
 * modified since caching, the cache entry is automatically invalidated and the script is recompiled.
 * <p>
 * Thread safety: This class is fully thread-safe and can be safely accessed from multiple threads.
 * 
 * @see PatternScriptLoader
 * @see CompiledScript
 * @since 1.0.0
 */
public class ScriptCache {

    /** Maximum number of scripts to cache */
    private static final int MAX_CACHE_SIZE = 100;

    /** Cache storage: file path -> cache entry */
    private final Map<String, CacheEntry> cache;

    /**
     * Create a new script cache.
     */
    public ScriptCache() {
        this.cache = new ConcurrentHashMap<>();
    }

    /**
     * Get a compiled script from cache, or compile it if not cached or stale.
     * <p>
     * This method:
     * <ol>
     * <li>Checks if the script is cached</li>
     * <li>Validates the cache entry isn't stale (file modified since caching)</li>
     * <li>If cached and valid, returns the cached script</li>
     * <li>Otherwise, loads and compiles the script</li>
     * <li>Stores the new compilation in the cache</li>
     * </ol>
     * 
     * @param scriptFile Script file to load
     * @param engine     Script engine to use for compilation
     * @return Compiled script
     * @throws ScriptException if compilation fails
     * @throws IOException     if the file cannot be read
     */
    public CompiledScript get(File scriptFile, ScriptEngine engine) throws ScriptException, IOException {
        if (scriptFile == null) {
            throw new IllegalArgumentException("Script file cannot be null");
        }
        if (engine == null) {
            throw new IllegalArgumentException("Script engine cannot be null");
        }
        if (!scriptFile.exists()) {
            throw new IOException("Script file does not exist: " + scriptFile.getAbsolutePath());
        }

        String path = scriptFile.getAbsolutePath();
        long modTime = scriptFile.lastModified();

        // Check cache
        CacheEntry entry = cache.get(path);
        if (entry != null && !entry.isStale(modTime)) {
            // Cache hit and still valid
            return entry.script;
        }

        // Cache miss or stale - compile the script
        String source = readFile(scriptFile);
        MemoryGuard.checkScriptSize(source, scriptFile.getName());

        CompiledScript compiled = engine.compile(source, scriptFile.getName());

        // Store in cache
        put(scriptFile, compiled);

        return compiled;
    }

    /**
     * Store a compiled script in the cache.
     * <p>
     * If the cache is full, the oldest entry (by cache time, not access time) will be evicted.
     * 
     * @param scriptFile Script file
     * @param script     Compiled script
     */
    public void put(File scriptFile, CompiledScript script) {
        if (scriptFile == null || script == null) {
            return;
        }

        // Evict oldest entry if cache is full
        if (cache.size() >= MAX_CACHE_SIZE) {
            evictOldest();
        }

        String path = scriptFile.getAbsolutePath();
        long modTime = scriptFile.lastModified();

        cache.put(path, new CacheEntry(script, modTime));
    }

    /**
     * Invalidate a specific script in the cache. The script will be recompiled on next access.
     * 
     * @param scriptFile Script file to invalidate
     */
    public void invalidate(File scriptFile) {
        if (scriptFile != null) {
            cache.remove(scriptFile.getAbsolutePath());
        }
    }

    /**
     * Clear all cached scripts. All scripts will be recompiled on next access.
     */
    public void clear() {
        cache.clear();
    }

    /**
     * Get the number of scripts currently cached.
     * 
     * @return Cache size
     */
    public int size() {
        return cache.size();
    }

    /**
     * Check if a script is cached.
     * 
     * @param scriptFile Script file
     * @return true if cached and not stale, false otherwise
     */
    public boolean isCached(File scriptFile) {
        if (scriptFile == null || !scriptFile.exists()) {
            return false;
        }

        String path = scriptFile.getAbsolutePath();
        long modTime = scriptFile.lastModified();

        CacheEntry entry = cache.get(path);
        return entry != null && !entry.isStale(modTime);
    }

    /**
     * Evict the oldest cache entry (by cache time, not access time).
     */
    private void evictOldest() {
        // Find entry with oldest cache time
        String oldestKey = cache.entrySet().stream().min(Comparator.comparing(e -> e.getValue().cachedAt))
                .map(Map.Entry::getKey).orElse(null);

        if (oldestKey != null) {
            cache.remove(oldestKey);
        }
    }

    /**
     * Read a file's contents as a UTF-8 string.
     * 
     * @param file File to read
     * @return File contents
     * @throws IOException if file cannot be read
     */
    private String readFile(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    /**
     * Cache entry holding a compiled script and its metadata.
     */
    private static class CacheEntry {

        final CompiledScript script;
        final long fileModTime;
        final long cachedAt;

        CacheEntry(CompiledScript script, long fileModTime) {
            this.script = script;
            this.fileModTime = fileModTime;
            this.cachedAt = System.currentTimeMillis();
        }

        /**
         * Check if this cache entry is stale (source file has been modified).
         * 
         * @param currentModTime Current file modification time
         * @return true if stale (file modified), false if still valid
         */
        boolean isStale(long currentModTime) {
            return fileModTime != currentModTime;
        }
    }
}
