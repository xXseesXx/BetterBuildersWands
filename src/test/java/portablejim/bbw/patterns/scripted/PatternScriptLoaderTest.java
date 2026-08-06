package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for PatternScriptLoader.
 */
public class PatternScriptLoaderTest {

    private File tempConfigDir;
    private File tempPatternsDir;
    private PatternScriptLoader loader;

    @Before
    public void setUp() throws IOException {
        // Create temporary config and patterns directories
        tempConfigDir = Files.createTempDirectory("bbw-test-config").toFile();
        tempPatternsDir = new File(tempConfigDir, "patterns");

        loader = new PatternScriptLoader(tempConfigDir);
    }

    @After
    public void tearDown() {
        // Clean up temporary files
        deleteRecursive(tempConfigDir);
    }

    private void deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                for (File f : files) {
                    deleteRecursive(f);
                }
            }
        }
        file.delete();
    }

    @Test
    public void testConstructorCreatesDirectory() {
        assertTrue("Patterns directory should be created", tempPatternsDir.exists());
        assertTrue("Patterns directory should be a directory", tempPatternsDir.isDirectory());
    }

    @Test
    public void testConstructorCreatesExamples() {
        // Examples should be created on first run
        File examplesDir = new File(tempPatternsDir, "examples");
        assertTrue("Examples directory should be created", examplesDir.exists());

        // Check for at least one example file
        File[] files = examplesDir.listFiles();
        assertNotNull("Examples directory should not be null", files);
        assertTrue("Should have at least one example file", files.length > 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullConfigDir() {
        new PatternScriptLoader(null);
    }

    @Test
    public void testDiscoverPatternsEmpty() {
        // Clear the examples
        deleteRecursive(new File(tempPatternsDir, "examples"));

        List<File> patterns = loader.discoverPatterns();
        assertNotNull("Pattern list should not be null", patterns);
        assertEquals("Should find no patterns in empty directory", 0, patterns.size());
    }

    @Test
    public void testDiscoverPatternsFindsLuaFiles() throws IOException {
        // Create test pattern files
        createTestPattern("test1.lua", "return function(x,y,z) return 0 end");
        createTestPattern("test2.lua", "return function(x,y,z) return 1 end");

        List<File> patterns = loader.discoverPatterns();

        // Should find at least our 2 test patterns (plus any examples)
        assertTrue("Should find at least 2 patterns", patterns.size() >= 2);

        // Verify our test patterns are in the list
        boolean foundTest1 = false;
        boolean foundTest2 = false;
        for (File f : patterns) {
            if (f.getName().equals("test1.lua")) foundTest1 = true;
            if (f.getName().equals("test2.lua")) foundTest2 = true;
        }

        assertTrue("Should find test1.lua", foundTest1);
        assertTrue("Should find test2.lua", foundTest2);
    }

    @Test
    public void testDiscoverPatternsRecursive() throws IOException {
        // Create nested directory structure
        File customDir = new File(tempPatternsDir, "custom");
        customDir.mkdir();

        createTestPattern("custom/nested.lua", "return function(x,y,z) return 0 end");

        List<File> patterns = loader.discoverPatterns();

        // Should find the nested pattern
        boolean foundNested = false;
        for (File f : patterns) {
            if (f.getName().equals("nested.lua")) {
                foundNested = true;
                break;
            }
        }

        assertTrue("Should find nested pattern", foundNested);
    }

    @Test
    public void testDiscoverPatternsIgnoresNonLuaFiles() throws IOException {
        // Create various file types
        createTestPattern("pattern.lua", "return function(x,y,z) return 0 end");
        createTestPattern("readme.txt", "This is not a Lua file");
        createTestPattern("config.json", "{}");

        List<File> patterns = loader.discoverPatterns();

        // Should only find .lua files
        for (File f : patterns) {
            assertTrue("Should only find .lua files: " + f.getName(), f.getName().endsWith(".lua"));
        }
    }

    @Test
    public void testLoadPatternSuccess() throws IOException, PatternLoadException {
        String patternSource = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return (relX + relZ) % 2\n"
                + "end\n"
                + "return pattern";

        createTestPattern("checkerboard.lua", patternSource);

        ScriptedPattern pattern = loader.loadPattern("checkerboard");

        assertNotNull("Pattern should not be null", pattern);
        assertEquals("Pattern name should match", "checkerboard", pattern.getName());
    }

    @Test(expected = PatternLoadException.class)
    public void testLoadPatternNotFound() throws PatternLoadException {
        loader.loadPattern("nonexistent");
    }

    @Test(expected = PatternLoadException.class)
    public void testLoadPatternNullName() throws PatternLoadException {
        loader.loadPattern(null);
    }

    @Test(expected = PatternLoadException.class)
    public void testLoadPatternEmptyName() throws PatternLoadException {
        loader.loadPattern("");
    }

    @Test(expected = PatternLoadException.class)
    public void testLoadPatternCompilationError() throws IOException, PatternLoadException {
        // Create pattern with syntax error
        createTestPattern("broken.lua", "this is not valid lua code!!!");

        loader.loadPattern("broken");
    }

    @Test
    public void testLoadPatternCaseInsensitive() throws IOException, PatternLoadException {
        String patternSource = "return function(x,y,z) return 0 end";
        createTestPattern("MyPattern.lua", patternSource);

        // Should find with different case
        ScriptedPattern pattern = loader.loadPattern("mypattern");
        assertNotNull("Should find pattern case-insensitively", pattern);
    }

    @Test
    public void testLoadPatternWithSubdirectory() throws IOException, PatternLoadException {
        File customDir = new File(tempPatternsDir, "custom");
        customDir.mkdir();

        String patternSource = "return function(x,y,z) return 0 end";
        createTestPattern("custom/mypattern.lua", patternSource);

        ScriptedPattern pattern = loader.loadPattern("custom/mypattern");
        assertNotNull("Should load pattern from subdirectory", pattern);
    }

    @Test
    public void testGetPatternName() throws IOException {
        // Create test patterns in different locations
        File rootPattern = new File(tempPatternsDir, "root.lua");
        rootPattern.createNewFile();

        File subDir = new File(tempPatternsDir, "subdir");
        subDir.mkdir();
        File subPattern = new File(subDir, "sub.lua");
        subPattern.createNewFile();

        // Test pattern name extraction
        assertEquals("root", loader.getPatternName(rootPattern));
        assertEquals("subdir/sub", loader.getPatternName(subPattern));
    }

    @Test
    public void testCaching() throws IOException, PatternLoadException {
        String patternSource = "return function(x,y,z) return 0 end";
        createTestPattern("cached.lua", patternSource);

        // Load pattern twice
        ScriptedPattern p1 = loader.loadPattern("cached");
        ScriptedPattern p2 = loader.loadPattern("cached");

        // Should use cached compiled script (same instance)
        assertSame("Should use cached script", p1.getScript(), p2.getScript());
    }

    @Test
    public void testCacheInvalidation() throws IOException, PatternLoadException, InterruptedException {
        File patternFile = new File(tempPatternsDir, "modified.lua");
        String source1 = "return function(x,y,z) return 0 end";
        writeToFile(patternFile, source1);

        // Load pattern
        ScriptedPattern p1 = loader.loadPattern("modified");

        // Wait a bit to ensure different modification time
        Thread.sleep(100);

        // Modify the file
        String source2 = "return function(x,y,z) return 1 end";
        writeToFile(patternFile, source2);

        // Load again - should recompile due to modification time change
        ScriptedPattern p2 = loader.loadPattern("modified");

        // Should have different compiled scripts
        assertNotSame("Should recompile modified pattern", p1.getScript(), p2.getScript());
    }

    @Test
    public void testClearCache() throws IOException, PatternLoadException {
        String patternSource = "return function(x,y,z) return 0 end";
        createTestPattern("test.lua", patternSource);

        // Load and cache
        loader.loadPattern("test");

        assertTrue("Pattern should be cached", loader.getCache().isCached(new File(tempPatternsDir, "test.lua")));

        // Clear cache
        loader.clearCache();

        assertFalse("Cache should be cleared", loader.getCache().isCached(new File(tempPatternsDir, "test.lua")));
    }

    @Test
    public void testInvalidateCache() throws IOException, PatternLoadException {
        File patternFile = new File(tempPatternsDir, "test.lua");
        String patternSource = "return function(x,y,z) return 0 end";
        writeToFile(patternFile, patternSource);

        // Load and cache
        loader.loadPattern("test");

        assertTrue("Pattern should be cached", loader.getCache().isCached(patternFile));

        // Invalidate specific pattern
        loader.invalidateCache(patternFile);

        assertFalse("Pattern should be invalidated", loader.getCache().isCached(patternFile));
    }

    // Helper methods

    private void createTestPattern(String relativePath, String content) throws IOException {
        File file = new File(tempPatternsDir, relativePath);
        file.getParentFile().mkdirs();
        writeToFile(file, content);
    }

    private void writeToFile(File file, String content) throws IOException {
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
        }
    }
}
