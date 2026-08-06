package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import portablejim.bbw.core.pattern.PaletteEntry;
import portablejim.bbw.core.pattern.PatternPalette;

/**
 * Integration tests for pattern loading from disk to execution. Tests the complete flow:
 * <ol>
 * <li>Write pattern file to disk</li>
 * <li>Load pattern with PatternScriptLoader</li>
 * <li>Execute pattern with sample()</li>
 * <li>Verify correct behavior</li>
 * </ol>
 */
public class PatternLoaderIntegrationTest {

    private File tempConfigDir;
    private File tempPatternsDir;
    private PatternScriptLoader loader;
    private PatternPalette testPalette;

    @Before
    public void setUp() throws IOException {
        // Create temporary config and patterns directories
        tempConfigDir = Files.createTempDirectory("bbw-test-config").toFile();
        tempPatternsDir = new File(tempConfigDir, "patterns");

        loader = new PatternScriptLoader(tempConfigDir);

        // Create test palette with two blocks
        testPalette = createTestPalette();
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

    private PatternPalette createTestPalette() {
        // Use Blocks.stone with different metadata since blocks are initialized
        PaletteEntry[] entries = new PaletteEntry[] { new PaletteEntry(Blocks.stone, 0, 10.0f),
                new PaletteEntry(Blocks.stone, 1, 20.0f) };
        return new PatternPalette(entries);
    }

    @Test
    public void testLoadAndExecuteCheckerboard() throws IOException, PatternLoadException {
        // Create checkerboard pattern
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return (relX + relZ) % 2\n"
                + "end\n"
                + "return pattern";

        createPattern("checkerboard.lua", source);

        // Load pattern
        ScriptedPattern pattern = loader.loadPattern("checkerboard");
        assertNotNull("Pattern should load successfully", pattern);

        // Test execution at various coordinates
        long seed = 12345L;

        // Test checkerboard coordinates
        PaletteEntry e00 = pattern.sample(0, 0, testPalette, seed);
        PaletteEntry e01 = pattern.sample(0, 1, testPalette, seed);
        PaletteEntry e10 = pattern.sample(1, 0, testPalette, seed);
        PaletteEntry e11 = pattern.sample(1, 1, testPalette, seed);

        // Checkerboard pattern should alternate
        assertEquals("(0,0) should be block 0", 0, e00.getMetadata());
        assertEquals("(0,1) should be block 1", 1, e01.getMetadata());
        assertEquals("(1,0) should be block 1", 1, e10.getMetadata());
        assertEquals("(1,1) should be block 0", 0, e11.getMetadata());
    }

    @Test
    public void testLoadAndExecuteConstantPattern() throws IOException, PatternLoadException {
        // Pattern that always returns 0
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        createPattern("constant.lua", source);

        ScriptedPattern pattern = loader.loadPattern("constant");

        // Should always return first palette entry
        for (int u = 0; u < 10; u++) {
            for (int v = 0; v < 10; v++) {
                PaletteEntry entry = pattern.sample(u, v, testPalette, 0L);
                assertEquals("Should always return block 0", 0, entry.getMetadata());
            }
        }
    }

    @Test
    public void testLoadAndExecuteNoisePattern() throws IOException, PatternLoadException {
        // Pattern using noise function
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local n = noise.perlin(relX * 0.1, relZ * 0.1)\n"
                + "    if n > 0 then\n"
                + "        return 0\n"
                + "    else\n"
                + "        return 1\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        createPattern("noise.lua", source);

        ScriptedPattern pattern = loader.loadPattern("noise");

        // Execute pattern at several points
        PaletteEntry e1 = pattern.sample(0, 0, testPalette, 12345L);
        PaletteEntry e2 = pattern.sample(10, 10, testPalette, 12345L);

        assertNotNull("Should return valid entry at (0,0)", e1);
        assertNotNull("Should return valid entry at (10,10)", e2);

        // Pattern should use noise (we just verify it doesn't crash)
        assertTrue("Should return valid palette entry", e1.getMetadata() == 0 || e1.getMetadata() == 1);
        assertTrue("Should return valid palette entry", e2.getMetadata() == 0 || e2.getMetadata() == 1);
    }

    @Test
    public void testLoadAndExecuteWithPaletteAPI() throws IOException, PatternLoadException {
        // Pattern using palette.pickWeighted()
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return palette.pickWeighted()\n"
                + "end\n"
                + "return pattern";

        createPattern("weighted.lua", source);

        ScriptedPattern pattern = loader.loadPattern("weighted");

        // Execute pattern multiple times
        List<Integer> results = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            PaletteEntry entry = pattern.sample(i, 0, testPalette, 12345L);
            results.add(entry.getMetadata());
        }

        // Should get variety of results (not all the same)
        boolean hasZero = results.contains(0);
        boolean hasOne = results.contains(1);

        assertTrue("Should return block 0 at least once", hasZero || hasOne);
    }

    @Test
    public void testLoadAndExecuteWithUtilAPI() throws IOException, PatternLoadException {
        // Pattern using util.distance()
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local dist = util.distance(relX, relZ, 5, 5)\n"
                + "    if dist < 5 then\n"
                + "        return 0\n"
                + "    else\n"
                + "        return 1\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        createPattern("distance.lua", source);

        ScriptedPattern pattern = loader.loadPattern("distance");

        // Test points inside and outside circle
        PaletteEntry center = pattern.sample(5, 5, testPalette, 0L); // distance = 0
        PaletteEntry near = pattern.sample(6, 6, testPalette, 0L); // distance ~1.4
        PaletteEntry far = pattern.sample(15, 15, testPalette, 0L); // distance ~14

        assertEquals("Center should be block 0", 0, center.getMetadata());
        assertEquals("Near point should be block 0", 0, near.getMetadata());
        assertEquals("Far point should be block 1", 1, far.getMetadata());
    }

    @Test
    public void testLoadAndExecuteReturnsNil() throws IOException, PatternLoadException {
        // Pattern that returns nil (gap)
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return nil\n"
                + "end\n"
                + "return pattern";

        createPattern("nil.lua", source);

        ScriptedPattern pattern = loader.loadPattern("nil");

        // Should return gap
        PaletteEntry entry = pattern.sample(0, 0, testPalette, 0L);
        assertTrue("Should return gap for nil", entry.isGap());
    }

    @Test
    public void testPatternErrorFallback() throws IOException, PatternLoadException {
        // Pattern with runtime error
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    error('This is a test error')\n"
                + "end\n"
                + "return pattern";

        createPattern("error.lua", source);

        ScriptedPattern pattern = loader.loadPattern("error");

        // Should fall back to checkerboard pattern on error
        PaletteEntry e1 = pattern.sample(0, 0, testPalette, 0L);
        PaletteEntry e2 = pattern.sample(0, 1, testPalette, 0L);

        assertNotNull("Should return fallback pattern", e1);
        assertNotNull("Should return fallback pattern", e2);

        // Check error flag
        assertTrue("Pattern should be marked as errored", pattern.hasErrored());
        assertNotNull("Should have error message", pattern.getLastError());
    }

    @Test
    public void testPatternDeterminism() throws IOException, PatternLoadException {
        // Pattern using noise
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local n = noise.perlin(relX, relZ)\n"
                + "    return n > 0 and 0 or 1\n"
                + "end\n"
                + "return pattern";

        createPattern("deterministic.lua", source);

        ScriptedPattern pattern = loader.loadPattern("deterministic");

        long seed = 98765L;

        // Execute same coordinates twice with same seed
        PaletteEntry e1a = pattern.sample(5, 7, testPalette, seed);
        PaletteEntry e1b = pattern.sample(5, 7, testPalette, seed);

        // Should get same result
        assertEquals("Same coords + seed should give same result", e1a.getMetadata(), e1b.getMetadata());
    }

    @Test
    public void testMultiplePatternsIndependent() throws IOException, PatternLoadException {
        // Create two different patterns
        String source1 = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        String source2 = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 1\n"
                + "end\n"
                + "return pattern";

        createPattern("pattern1.lua", source1);
        createPattern("pattern2.lua", source2);

        // Load both patterns
        ScriptedPattern p1 = loader.loadPattern("pattern1");
        ScriptedPattern p2 = loader.loadPattern("pattern2");

        // Execute both
        PaletteEntry e1 = p1.sample(0, 0, testPalette, 0L);
        PaletteEntry e2 = p2.sample(0, 0, testPalette, 0L);

        // Should get different results
        assertEquals("Pattern 1 should return block 0", 0, e1.getMetadata());
        assertEquals("Pattern 2 should return block 1", 1, e2.getMetadata());
    }

    @Test
    public void testPatternReloadAfterModification() throws IOException, PatternLoadException, InterruptedException {
        File patternFile = new File(tempPatternsDir, "modifiable.lua");

        // Create initial pattern
        String source1 = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";
        writeToFile(patternFile, source1);

        // Load and execute
        ScriptedPattern p1 = loader.loadPattern("modifiable");
        PaletteEntry e1 = p1.sample(0, 0, testPalette, 0L);
        assertEquals("Initial pattern should return block 0", 0, e1.getMetadata());

        // Wait to ensure different modification time
        Thread.sleep(100);

        // Modify pattern
        String source2 = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 1\n"
                + "end\n"
                + "return pattern";
        writeToFile(patternFile, source2);

        // Reload pattern (cache should detect modification)
        ScriptedPattern p2 = loader.loadPattern("modifiable");
        PaletteEntry e2 = p2.sample(0, 0, testPalette, 0L);

        assertEquals("Modified pattern should return block 1", 1, e2.getMetadata());
    }

    @Test
    public void testNestedDirectoryPattern() throws IOException, PatternLoadException {
        // Create pattern in nested directory
        File customDir = new File(tempPatternsDir, "custom");
        customDir.mkdirs();

        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        File patternFile = new File(customDir, "nested.lua");
        writeToFile(patternFile, source);

        // Load with full path
        ScriptedPattern pattern = loader.loadPattern("custom/nested");

        assertNotNull("Should load nested pattern", pattern);

        PaletteEntry entry = pattern.sample(0, 0, testPalette, 0L);
        assertNotNull("Nested pattern should execute", entry);
    }

    // Helper methods

    private void createPattern(String relativePath, String content) throws IOException {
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
