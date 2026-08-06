package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import portablejim.bbw.core.pattern.PaletteEntry;
import portablejim.bbw.core.pattern.PatternPalette;

/**
 * Unit tests for ScriptedPattern.
 * <p>
 * Tests the bridge between IPlacementPattern and the script engine, including:
 * <ul>
 * <li>Successful script execution</li>
 * <li>Coordinate transformation</li>
 * <li>Error handling and fallback behavior</li>
 * <li>Edge cases (nil returns, invalid indices)</li>
 * </ul>
 */
public class ScriptedPatternTest {

    private ScriptEngine engine;

    @Before
    public void setUp() {
        engine = new ScriptEngine();
    }

    /**
     * Create a test palette with 3 entries (using same block with different metadata).
     */
    private PatternPalette createTestPalette() {
        PaletteEntry[] entries = new PaletteEntry[] { new PaletteEntry(Blocks.stone, 0, 10.0f),
                new PaletteEntry(Blocks.stone, 1, 20.0f), new PaletteEntry(Blocks.stone, 2, 30.0f), };
        return new PatternPalette(entries);
    }

    @Test
    public void testConstructor() throws Exception {
        // Create a simple pattern
        CompiledScript script = engine.compile("function pattern() return 0 end; return pattern", "test.lua");
        \
        PatternPalette palette = createTestPalette();

        assertEquals("Test Pattern", pattern.getName());
        assertFalse(pattern.hasErrored());
        assertNull(pattern.getLastError());
        assertSame(script, pattern.getScript());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullScript() {
        new ScriptedPattern(null, "Test");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullName() throws Exception {
        CompiledScript script = engine.compile("function pattern() return 0 end; return pattern", "test.lua");
        new ScriptedPattern(script, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorEmptyName() throws Exception {
        CompiledScript script = engine.compile("function pattern() return 0 end; return pattern", "test.lua");
        new ScriptedPattern(script, "");
    }

    @Test
    public void testSimplePattern() throws Exception {
        // Pattern that always returns index 1
        CompiledScript script = engine.compile("function pattern(x, y, z) return 1 end; return pattern", "test.lua");
        \
        PatternPalette palette = createTestPalette();
        PatternPalette palette = createTestPalette();

        // Sample multiple positions
        for (int u = 0; u < 5; u++) {
            for (int v = 0; v < 5; v++) {
                PaletteEntry entry = pattern.sample(u, v, palette, 12345L);
                assertNotNull(entry);
                assertFalse(entry.isGap);
                // Should be index 1 = stone with meta 1
                assertEquals(Blocks.stone, entry.block);
                assertEquals(1, entry.meta);
            }
        }

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testCoordinateTransform() throws Exception {
        // Pattern that uses coordinates to determine output
        // Returns relX + relZ mod 3
        String source = "function pattern(x, y, z, relX, relY, relZ)\n" + "    return (relX + relZ) % 3\n" + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "coordinate.lua");
        \
        PatternPalette palette = createTestPalette();

        // Test that relU maps to relX and relV maps to relZ
        PaletteEntry entry00 = pattern.sample(0, 0, palette, 12345L); // (0+0) % 3 = 0
        assertEquals(Blocks.stone, entry00.block);
        assertEquals(0, entry00.meta);

        PaletteEntry entry11 = pattern.sample(1, 1, palette, 12345L); // (1+1) % 3 = 2
        assertEquals(Blocks.stone, entry11.block);
        assertEquals(2, entry11.meta);

        PaletteEntry entry21 = pattern.sample(2, 1, palette, 12345L); // (2+1) % 3 = 0
        assertEquals(Blocks.stone, entry21.block);
        assertEquals(0, entry21.meta);

        PaletteEntry entry32 = pattern.sample(3, 2, palette, 12345L); // (3+2) % 3 = 2
        assertEquals(Blocks.stone, entry32.block);
        assertEquals(2, entry32.meta);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testNilReturn() throws Exception {
        // Pattern that returns nil for gaps
        String source = "function pattern(x, y, z, relX, relY, relZ)\n" + "    if (relX + relZ) % 2 == 0 then\n"
                + "        return 0\n" + "    else\n" + "        return nil  -- gap\n" + "    end\n" + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "gap.lua");
        \
        PatternPalette palette = createTestPalette();

        // Test gap positions
        PaletteEntry entry01 = pattern.sample(0, 1, palette, 12345L); // odd sum = gap
        assertTrue(entry01.isGap);

        PaletteEntry entry10 = pattern.sample(1, 0, palette, 12345L); // odd sum = gap
        assertTrue(entry10.isGap);

        // Test non-gap positions
        PaletteEntry entry00 = pattern.sample(0, 0, palette, 12345L); // even sum = block
        assertFalse(entry00.isGap);
        assertEquals(Blocks.stone, entry00.block);

        PaletteEntry entry11 = pattern.sample(1, 1, palette, 12345L); // even sum = block
        assertFalse(entry11.isGap);
        assertEquals(Blocks.stone, entry11.block);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testNegativeReturn() throws Exception {
        // Pattern that returns negative values (treated as gaps)
        String source = "function pattern(x, y, z)\n" + "    return -1\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "negative.lua");
        \
        PatternPalette palette = createTestPalette();

        PaletteEntry entry = pattern.sample(0, 0, palette, 12345L);
        assertTrue(entry.isGap);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testOutOfRangeIndex() throws Exception {
        // Pattern that returns index beyond palette size
        String source = "function pattern(x, y, z)\n" + "    return 99  -- way beyond palette size\n" + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "outofrange.lua");
        \
        PatternPalette palette = createTestPalette();

        // Out of range index should return gap (per PatternPalette.getNonGap behavior)
        PaletteEntry entry = pattern.sample(0, 0, palette, 12345L);
        assertTrue(entry.isGap);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testRuntimeError() throws Exception {
        // Pattern with runtime error (divide by zero)
        String source = "function pattern(x, y, z)\n" + "    local n = 1 / 0  -- error\n" + "    return 0\n"
                + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "error.lua");
        \
        PatternPalette palette = createTestPalette();

        // First call should trigger error and use fallback
        PaletteEntry entry1 = pattern.sample(0, 0, palette, 12345L);
        assertNotNull(entry1);

        // Pattern should have recorded the error
        assertTrue(pattern.hasErrored());
        assertNotNull(pattern.getLastError());

        // Subsequent calls should continue to use fallback
        PaletteEntry entry2 = pattern.sample(1, 1, palette, 12345L);
        assertNotNull(entry2);
    }

    @Test
    public void testFallbackCheckerboard() throws Exception {
        // Pattern that always throws error
        String source = "function pattern(x, y, z)\n" + "    error('intentional error')\n" + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "fallback.lua");
        \
        PatternPalette palette = createTestPalette();

        // Test that fallback produces checkerboard
        PaletteEntry entry00 = pattern.sample(0, 0, palette, 12345L);
        PaletteEntry entry01 = pattern.sample(0, 1, palette, 12345L);
        PaletteEntry entry10 = pattern.sample(1, 0, palette, 12345L);
        PaletteEntry entry11 = pattern.sample(1, 1, palette, 12345L);

        // Checkerboard: (0,0) and (1,1) same, (0,1) and (1,0) same but different from first
        assertEquals(entry00.meta, entry11.meta);
        assertEquals(entry01.meta, entry10.meta);
        assertNotEquals(entry00.meta, entry01.meta);

        assertTrue(pattern.hasErrored());
    }

    @Test
    public void testFallbackSingleBlock() throws Exception {
        // Test fallback with single-block palette
        PaletteEntry[] singleEntry = new PaletteEntry[] { new PaletteEntry(Blocks.stone, 0, 1.0f), };
        PatternPalette singlePalette = new PatternPalette(singleEntry);

        String source = "function pattern(x, y, z)\n" + "    error('error')\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "fallback_single.lua");
        \
        PatternPalette palette = createTestPalette();

        // All positions should return the single block
        for (int u = 0; u < 3; u++) {
            for (int v = 0; v < 3; v++) {
                PaletteEntry entry = pattern.sample(u, v, singlePalette, 12345L);
                assertNotNull(entry);
                assertFalse(entry.isGap);
                assertEquals(Blocks.stone, entry.block);
            }
        }

        assertTrue(pattern.hasErrored());
    }

    @Test
    public void testFallbackEmptyPalette() throws Exception {
        // Test fallback with all-gap palette
        PaletteEntry[] gapEntries = new PaletteEntry[] { PaletteEntry.gap(), PaletteEntry.gap(), };
        PatternPalette gapPalette = new PatternPalette(gapEntries);

        String source = "function pattern(x, y, z)\n" + "    error('error')\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "fallback_gap.lua");
        \
        PatternPalette palette = createTestPalette();

        // All positions should return gap
        PaletteEntry entry = pattern.sample(0, 0, gapPalette, 12345L);
        assertTrue(entry.isGap);

        assertTrue(pattern.hasErrored());
    }

    @Test
    public void testPaletteAPIIntegration() throws Exception {
        // Pattern that uses palette API
        String source = "function pattern(x, y, z, relX, relY, relZ, palette)\n" + "    local size = palette.size()\n"
                + "    return (relX + relZ) % size\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "palette_api.lua");
        \
        PatternPalette palette = createTestPalette();

        // Palette has 3 blocks, so indices cycle 0, 1, 2
        PaletteEntry entry00 = pattern.sample(0, 0, palette, 12345L); // 0 % 3 = 0
        assertEquals(Blocks.stone, entry00.block);

        PaletteEntry entry11 = pattern.sample(1, 1, palette, 12345L); // 2 % 3 = 2
        assertEquals(Blocks.grass, entry11.block);

        PaletteEntry entry12 = pattern.sample(1, 2, palette, 12345L); // 3 % 3 = 0
        assertEquals(Blocks.stone, entry12.block);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testNoiseAPIIntegration() throws Exception {
        // Pattern that uses noise API
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise)\n"
                + "    local n = noise.perlin(x * 0.1, z * 0.1)\n" + "    if n > 0 then\n" + "        return 0\n"
                + "    else\n" + "        return 1\n" + "    end\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "noise_api.lua");
        \
        PatternPalette palette = createTestPalette();

        // Just test that it doesn't crash
        PaletteEntry entry = pattern.sample(5, 5, palette, 12345L);
        assertNotNull(entry);
        assertFalse(entry.isGap);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testDeterminism() throws Exception {
        // Pattern should produce same output for same seed
        String source = "function pattern(x, y, z, relX, relY, relZ, palette)\n"
                + "    return palette.pickWeighted()\n" + "end\n" + "return pattern";

        CompiledScript script = engine.compile(source, "deterministic.lua");
        \
        PatternPalette palette = createTestPalette();

        long seed = 99999L;

        // Sample same position multiple times with same seed
        PaletteEntry entry1 = pattern.sample(5, 7, palette, seed);
        PaletteEntry entry2 = pattern.sample(5, 7, palette, seed);
        PaletteEntry entry3 = pattern.sample(5, 7, palette, seed);

        // All should be the same block
        assertEquals(entry1.block, entry2.block);
        assertEquals(entry2.block, entry3.block);
        assertEquals(entry1.meta, entry2.meta);
        assertEquals(entry2.meta, entry3.meta);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testThreadSafety() throws Exception {
        // Test that multiple threads can use the same pattern simultaneously
        String source = "function pattern(x, y, z, relX, relY, relZ)\n" + "    return (relX + relZ) % 3\n" + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "threadsafe.lua");
        final \
        PatternPalette palette = createTestPalette();

        // Create multiple threads that sample the pattern
        Thread[] threads = new Thread[4];
        final boolean[] success = new boolean[threads.length];

        for (int i = 0; i < threads.length; i++) {
            final int threadIndex = i;
            threads[i] = new Thread(() -> {
                try {
                    for (int u = 0; u < 10; u++) {
                        for (int v = 0; v < 10; v++) {
                            PaletteEntry entry = pattern.sample(u, v, palette, 12345L);
                            assertNotNull(entry);
                        }
                    }
                    success[threadIndex] = true;
                } catch (Exception e) {
                    e.printStackTrace();
                    success[threadIndex] = false;
                }
            });
        }

        // Start all threads
        for (Thread thread : threads) {
            thread.start();
        }

        // Wait for completion
        for (Thread thread : threads) {
            thread.join(5000); // 5 second timeout
        }

        // Verify all succeeded
        for (int i = 0; i < success.length; i++) {
            assertTrue("Thread " + i + " failed", success[i]);
        }

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testToString() throws Exception {
        CompiledScript script = engine.compile("function pattern() return 0 end; return pattern", "test.lua");
        \
        PatternPalette palette = createTestPalette();

        String str = pattern.toString();
        assertTrue(str.contains("Test Pattern"));
        assertTrue(str.contains("test.lua"));
        assertTrue(str.contains("hasErrored=false"));
    }
}
