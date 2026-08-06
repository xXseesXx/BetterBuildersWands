package portablejim.bbw.patterns.scripted;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import portablejim.bbw.BetterBuildersWandsMod;

/**
 * Loads Lua pattern scripts from disk, compiles them, and manages caching.
 * <p>
 * This class is responsible for:
 * <ul>
 * <li>Discovering .lua files in the patterns directory</li>
 * <li>Loading and compiling script files</li>
 * <li>Caching compiled scripts with file modification tracking</li>
 * <li>Creating example patterns on first run</li>
 * </ul>
 * <p>
 * Pattern files are loaded from {@code config/betterbuilderswands/patterns/} and subdirectories.
 * <p>
 * Thread safety: This class is thread-safe for discovery and loading operations.
 * 
 * @see ScriptedPattern
 * @see ScriptCache
 * @since 1.0.0
 */
public class PatternScriptLoader {

    private final File patternsDir;
    private final ScriptCache cache;

    /**
     * Create a new pattern script loader.
     * 
     * @param configDir The config directory (typically {@code config/betterbuilderswands/})
     * @throws IllegalArgumentException if configDir is null
     */
    public PatternScriptLoader(File configDir) {
        if (configDir == null) {
            throw new IllegalArgumentException("Config directory cannot be null");
        }

        this.patternsDir = new File(configDir, "patterns");
        this.cache = new ScriptCache();

        // Ensure directory exists and create examples on first run
        ensurePatternsDirectory();
    }

    /**
     * Ensure the patterns directory exists and create example patterns if this is the first run.
     */
    private void ensurePatternsDirectory() {
        if (!patternsDir.exists()) {
            if (patternsDir.mkdirs()) {
                BetterBuildersWandsMod.logger.info("Created patterns directory: " + patternsDir.getAbsolutePath());
                createExamplePatterns();
            } else {
                BetterBuildersWandsMod.logger
                        .error("Failed to create patterns directory: " + patternsDir.getAbsolutePath());
            }
        }
    }

    /**
     * Discover all .lua pattern files recursively in the patterns directory.
     * 
     * @return List of pattern files, never null (may be empty)
     */
    public List<File> discoverPatterns() {
        List<File> patterns = new ArrayList<>();
        if (patternsDir.exists() && patternsDir.isDirectory()) {
            discoverRecursive(patternsDir, patterns);
        }
        return patterns;
    }

    /**
     * Recursively discover .lua files in the given directory.
     * 
     * @param dir      Directory to search
     * @param patterns List to accumulate discovered patterns
     */
    private void discoverRecursive(File dir, List<File> patterns) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                // Recurse into subdirectories
                discoverRecursive(file, patterns);
            } else if (file.getName().toLowerCase().endsWith(".lua")) {
                // Found a Lua pattern file
                patterns.add(file);
            }
        }
    }

    /**
     * Load and compile a pattern by name.
     * <p>
     * This method:
     * <ol>
     * <li>Searches for a .lua file matching the pattern name</li>
     * <li>Checks the cache for a compiled version</li>
     * <li>If not cached or stale, loads and compiles the script</li>
     * <li>Caches the compiled script for future use</li>
     * <li>Returns a ScriptedPattern instance</li>
     * </ol>
     * 
     * @param name Pattern name (without .lua extension)
     * @return Compiled pattern instance
     * @throws PatternLoadException if the pattern file is not found, cannot be read, or fails to compile
     */
    public ScriptedPattern loadPattern(String name) throws PatternLoadException {
        if (name == null || name.isEmpty()) {
            throw new PatternLoadException("Pattern name cannot be null or empty");
        }

        // Find the pattern file
        File patternFile = findPattern(name);
        if (patternFile == null) {
            throw new PatternLoadException("Pattern not found: " + name);
        }

        try {
            // Try to get from cache
            ScriptEngine engine = new ScriptEngine(); // Temporary engine for compilation
            CompiledScript compiled = cache.get(patternFile, engine);

            // Create and return ScriptedPattern instance
            return new ScriptedPattern(compiled, name);

        } catch (ScriptException e) {
            throw new PatternLoadException("Failed to compile pattern: " + name, e);
        } catch (IOException e) {
            throw new PatternLoadException("Failed to read pattern file: " + patternFile.getName(), e);
        }
    }

    /**
     * Find a pattern file by name.
     * <p>
     * This method searches for patterns in the following order:
     * <ol>
     * <li>Exact match: {@code patterns/name.lua}</li>
     * <li>Case-insensitive search in all discovered patterns</li>
     * </ol>
     * 
     * @param name Pattern name (without .lua extension)
     * @return Pattern file, or null if not found
     */
    private File findPattern(String name) {
        // Try exact match in root patterns directory
        File exactMatch = new File(patternsDir, name + ".lua");
        if (exactMatch.exists() && exactMatch.isFile()) {
            return exactMatch;
        }

        // Try case-insensitive recursive search
        List<File> allPatterns = discoverPatterns();
        for (File file : allPatterns) {
            String fileName = getPatternName(file);
            if (fileName.equalsIgnoreCase(name)) {
                return file;
            }
        }

        // Not found
        return null;
    }

    /**
     * Get the pattern name from a file. The name includes subdirectory paths relative to the patterns directory.
     * <p>
     * Examples:
     * <ul>
     * <li>{@code patterns/checkerboard.lua} → {@code "checkerboard"}</li>
     * <li>{@code patterns/examples/ripples.lua} → {@code "examples/ripples"}</li>
     * <li>{@code patterns/custom/my_pattern.lua} → {@code "custom/my_pattern"}</li>
     * </ul>
     * 
     * @param file Pattern file
     * @return Pattern name with subdirectory path
     */
    public String getPatternName(File file) {
        // Get relative path from patterns directory
        String absolutePath = file.getAbsolutePath();
        String basePath = patternsDir.getAbsolutePath();

        if (absolutePath.startsWith(basePath)) {
            String relativePath = absolutePath.substring(basePath.length() + 1);
            // Remove .lua extension and normalize path separators
            relativePath = relativePath.replace(".lua", "").replace("\\", "/");
            return relativePath;
        }

        // Fallback: just the filename without extension
        return file.getName().replace(".lua", "");
    }

    /**
     * Read a file's contents as a UTF-8 string.
     * 
     * @param file File to read
     * @return File contents as string
     * @throws IOException if file cannot be read
     */
    private String readFile(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    /**
     * Create example patterns in the patterns/examples/ directory. Called on first run when the patterns directory is
     * created.
     */
    private void createExamplePatterns() {
        File examplesDir = new File(patternsDir, "examples");
        if (!examplesDir.exists()) {
            if (!examplesDir.mkdirs()) {
                BetterBuildersWandsMod.logger.error("Failed to create examples directory");
                return;
            }
        }

        // Copy example patterns from resources
        String[] exampleFiles = { "README.txt", "checkerboard.lua", "natural_stone.lua", "ripples.lua", "bricks.lua",
                "voronoi_cells.lua" };

        int successCount = 0;
        for (String fileName : exampleFiles) {
            String resourcePath = "/patterns/examples/" + fileName;
            File targetFile = new File(examplesDir, fileName);

            if (writeResource(resourcePath, targetFile)) {
                successCount++;
            }
        }

        BetterBuildersWandsMod.logger
                .info("Created " + successCount + " example patterns in " + examplesDir.getAbsolutePath());
    }

    /**
     * Write a resource from the jar to a file.
     * 
     * @param resourcePath Path to resource (e.g., "/patterns/examples/checkerboard.lua")
     * @param targetFile   Target file to write to
     * @return true if successful, false otherwise
     */
    private boolean writeResource(String resourcePath, File targetFile) {
        // Don't overwrite existing files
        if (targetFile.exists()) {
            return false;
        }

        try (InputStream in = getClass().getResourceAsStream(resourcePath);
                OutputStream out = new FileOutputStream(targetFile)) {

            if (in == null) {
                BetterBuildersWandsMod.logger.warn("Resource not found: " + resourcePath);
                return false;
            }

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }

            return true;

        } catch (IOException e) {
            BetterBuildersWandsMod.logger.error("Failed to write resource " + resourcePath + " to " + targetFile, e);
            return false;
        }
    }

    /**
     * Get the patterns directory.
     * 
     * @return Patterns directory
     */
    public File getPatternsDir() {
        return patternsDir;
    }

    /**
     * Clear the script cache. Forces all patterns to be recompiled on next load.
     */
    public void clearCache() {
        cache.clear();
    }

    /**
     * Invalidate a specific pattern in the cache. The pattern will be recompiled on next load.
     * 
     * @param patternFile Pattern file to invalidate
     */
    public void invalidateCache(File patternFile) {
        cache.invalidate(patternFile);
    }

    /**
     * Get the script cache instance.
     * 
     * @return Script cache
     */
    public ScriptCache getCache() {
        return cache;
    }
}
