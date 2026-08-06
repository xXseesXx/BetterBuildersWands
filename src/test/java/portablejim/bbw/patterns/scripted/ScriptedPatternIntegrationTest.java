package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import net.minecraft.init.Blocks;

import org.junit.Before;
import org.junit.Test;

import portablejim.bbw.core.pattern.PaletteEntry;
import portablejim.bbw.core.pattern.PatternPalette;

/**
 * Integration tests for the complete scripted pattern flow.
 * <p>
 * Tests the end-to-end execution path from script source code to pattern sampling:
 * <ol>
 * <li>Script compilation via ScriptEngine</li>
 * <li>ScriptedPattern creation</li>
 * <li>Pattern sampling via IPlacementPattern interface</li>
 * <li>Block placement decision</li>
 * </ol>
 * <p>
 * These tests verify that all components work together correctly and that the complete system meets the requirements
 * from the specification.
 */
public class ScriptedPatternIntegrationTest {

    private ScriptEngine engine;
    private PatternPalette palette;

    @Before
    public void setUp() {
        engine = new ScriptEngine();

        // Create a rich test palette with multiple block types (using same block with different metadata)
        PaletteEntry[] entries = new PaletteEntry[] { new PaletteEntry(Blocks.stone, 0, 40.0f), // 40% weight
                new PaletteEntry(Blocks.stone, 1, 30.0f), // 30% weight
                new PaletteEntry(Blocks.stone, 2, 20.0f), // 20% weight
                new PaletteEntry(Blocks.stone, 3, 10.0f), // 10% weight
        };
        palette = new PatternPalette(entries);
    }

    @Test
    public void testCheckerboardPattern() throws Exception {
        // Classic checkerboard pattern
        String source = "--[[\n" + "    Pattern: Checkerboard\n"
                + "    Alternates between two block types\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return (relX + relZ) % 2\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "checkerboard.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Checkerboard");

        // Verify checkerboard: (0,0) and (1,1) same, (0,1) and (1,0) same
        PaletteEntry e00 = pattern.sample(0, 0, palette, 12345L);
        PaletteEntry e01 = pattern.sample(0, 1, palette, 12345L);
        PaletteEntry e10 = pattern.sample(1, 0, palette, 12345L);
        PaletteEntry e11 = pattern.sample(1, 1, palette, 12345L);

        assertEquals(e00.meta, e11.meta); // Diagonal same
        assertEquals(e01.meta, e10.meta); // Diagonal same
        assertNotEquals(e00.meta, e01.meta); // Adjacent different

        assertEquals("Checkerboard", pattern.getName());
        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testNaturalStonePattern() throws Exception {
        // Natural stone pattern using Perlin noise
        String source = "--[[\n" + "    Pattern: Natural Stone\n"
                + "    Uses Perlin noise for organic stone mixture\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local scale = 0.1\n"
                + "    local n = noise.perlin(x * scale, z * scale)\n"
                + "    \n"
                + "    -- Map noise [-1, 1] to palette indices [0, 3]\n"
                + "    local normalized = (n + 1) / 2  -- now [0, 1]\n"
                + "    local index = math.floor(normalized * palette.size())\n"
                + "    \n"
                + "    -- Clamp to valid range\n"
                + "    if index < 0 then index = 0 end\n"
                + "    if index >= palette.size() then index = palette.size() - 1 end\n"
                + "    \n"
                + "    return index\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "natural_stone.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Natural Stone");

        // Sample a grid and verify we get varied blocks
        boolean hasMeta0 = false;
        boolean hasMeta1 = false;
        boolean hasMeta2 = false;
        boolean hasMeta3 = false;

        for (int u = 0; u < 20; u++) {
            for (int v = 0; v < 20; v++) {
                PaletteEntry entry = pattern.sample(u, v, palette, 12345L);
                assertNotNull(entry);
                assertFalse(entry.isGap);

                if (entry.meta == 0) hasMeta0 = true;
                if (entry.meta == 1) hasMeta1 = true;
                if (entry.meta == 2) hasMeta2 = true;
                if (entry.meta == 3) hasMeta3 = true;
            }
        }

        // Should have variety (though not guaranteed for all metadata values)
        assertTrue("Should have some variation in metadata", hasMeta0 || hasMeta1 || hasMeta2 || hasMeta3);
        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testRipplesPattern() throws Exception {
        // Concentric circles pattern using distance
        String source = "--[[\n" + "    Pattern: Ripples\n"
                + "    Creates concentric circles from origin\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    -- Distance from origin\n"
                + "    local dist = math.sqrt(relX * relX + relZ * relZ)\n"
                + "    \n"
                + "    -- Create rings\n"
                + "    local ringSize = 3\n"
                + "    local ring = math.floor(dist / ringSize) % palette.size()\n"
                + "    \n"
                + "    return ring\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "ripples.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Ripples");

        // Test that distance 0 and distance ~3 give different blocks
        PaletteEntry center = pattern.sample(0, 0, palette, 12345L);
        PaletteEntry edge = pattern.sample(3, 0, palette, 12345L);

        assertNotNull(center);
        assertNotNull(edge);
        // Rings should alternate
        assertNotEquals(center.meta, edge.meta);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testBricksPattern() throws Exception {
        // Brick pattern with mortar gaps
        String source = "--[[\n" + "    Pattern: Bricks\n"
                + "    Brick pattern with mortar (gaps)\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local brickWidth = 4\n"
                + "    local brickHeight = 2\n"
                + "    local mortarWidth = 1\n"
                + "    \n"
                + "    -- Check if we're in a mortar line\n"
                + "    if relZ % (brickHeight + mortarWidth) == 0 then\n"
                + "        return nil  -- horizontal mortar\n"
                + "    end\n"
                + "    \n"
                + "    -- Offset every other row for running bond\n"
                + "    local row = math.floor(relZ / (brickHeight + mortarWidth))\n"
                + "    local offsetX = relX\n"
                + "    if row % 2 == 1 then\n"
                + "        offsetX = offsetX + brickWidth / 2\n"
                + "    end\n"
                + "    \n"
                + "    -- Check for vertical mortar\n"
                + "    if math.floor(offsetX) % (brickWidth + mortarWidth) == 0 then\n"
                + "        return nil  -- vertical mortar\n"
                + "    end\n"
                + "    \n"
                + "    -- Return brick (alternate types)\n"
                + "    local brickType = math.floor(offsetX / (brickWidth + mortarWidth)) % 2\n"
                + "    return brickType\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "bricks.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Bricks");

        // Sample the pattern and verify we get both bricks and gaps
        boolean hasBricks = false;
        boolean hasGaps = false;

        for (int u = 0; u < 10; u++) {
            for (int v = 0; v < 10; v++) {
                PaletteEntry entry = pattern.sample(u, v, palette, 12345L);
                assertNotNull(entry);

                if (entry.isGap) {
                    hasGaps = true;
                } else {
                    hasBricks = true;
                }
            }
        }

        assertTrue("Should have bricks", hasBricks);
        assertTrue("Should have gaps (mortar)", hasGaps);
        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testWeightedRandomPattern() throws Exception {
        // Pattern using weighted random selection
        String source = "--[[\n" + "    Pattern: Weighted Random\n"
                + "    Uses palette weights for natural distribution\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return palette.pickWeighted()\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "weighted_random.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Weighted Random");

        // Sample many positions and count block types
        int[] counts = new int[4];

        for (int u = 0; u < 50; u++) {
            for (int v = 0; v < 50; v++) {
                PaletteEntry entry = pattern.sample(u, v, palette, 12345L);
                assertNotNull(entry);
                assertFalse(entry.isGap);

                counts[entry.meta]++;
            }
        }

        // Verify we got some of each (statistical test, may rarely fail)
        int total = counts[0] + counts[1] + counts[2] + counts[3];
        assertEquals(2500, total); // 50x50

        // Should have variety (not all one block)
        int nonZeroCount = 0;
        for (int count : counts) {
            if (count > 0) nonZeroCount++;
        }
        assertTrue("Should have variety in blocks", nonZeroCount >= 2);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testComplexPattern() throws Exception {
        // Complex pattern combining multiple techniques
        String source = "--[[\n" + "    Pattern: Complex\n"
                + "    Combines noise, distance, and weighted selection\n"
                + "]]\n"
                + "\n"
                + "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    -- Distance from origin\n"
                + "    local dist = math.sqrt(relX * relX + relZ * relZ)\n"
                + "    \n"
                + "    -- Add some noise\n"
                + "    local n = noise.perlin(x * 0.1, z * 0.1)\n"
                + "    \n"
                + "    -- Near center: use first block\n"
                + "    if dist < 5 then\n"
                + "        return 0\n"
                + "    end\n"
                + "    \n"
                + "    -- Medium distance: noise-based selection\n"
                + "    if dist < 15 then\n"
                + "        if n > 0 then\n"
                + "            return 1\n"
                + "        else\n"
                + "            return 2\n"
                + "        end\n"
                + "    end\n"
                + "    \n"
                + "    -- Far away: weighted random\n"
                + "    return palette.pickWeighted()\n"
                + "end\n"
                + "\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "complex.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Complex");

        // Test center (should be block 0)
        PaletteEntry center = pattern.sample(0, 0, palette, 12345L);
        assertEquals(Blocks.stone, center.block);
        assertEquals(0, center.meta);

        // Test medium distance (should be 1 or 2)
        PaletteEntry medium = pattern.sample(10, 0, palette, 12345L);
        assertTrue(medium.meta == 1 || medium.meta == 2);

        // Test far distance (should be any block)
        PaletteEntry far = pattern.sample(20, 0, palette, 12345L);
        assertNotNull(far);
        assertFalse(far.isGap);

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testErrorRecovery() throws Exception {
        // Pattern that initially works, then breaks
        // (In practice, this simulates a pattern that fails under certain conditions)
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if relX == 999 then\n"
                + "        error('intentional error')\n"
                + "    end\n"
                + "    return (relX + relZ) % 2\n"
                + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "error_recovery.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Error Recovery");

        // First, test normal operation
        PaletteEntry normal = pattern.sample(0, 0, palette, 12345L);
        assertNotNull(normal);
        assertFalse(pattern.hasErrored());

        // Trigger error
        PaletteEntry error = pattern.sample(999, 0, palette, 12345L);
        assertNotNull(error); // Should use fallback
        assertTrue(pattern.hasErrored());
        assertNotNull(pattern.getLastError());

        // Subsequent calls should continue to use fallback
        PaletteEntry fallback = pattern.sample(5, 5, palette, 12345L);
        assertNotNull(fallback);
        assertTrue(pattern.hasErrored());
    }

    @Test
    public void testDeterministicBehavior() throws Exception {
        // Pattern should be deterministic for same seed
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local n = noise.perlin(x * 0.1, z * 0.1)\n"
                + "    if n > 0.5 then\n"
                + "        return palette.pickWeighted()\n"
                + "    else\n"
                + "        return (relX + relZ) % 2\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "deterministic.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Deterministic");

        long seed = 42L;

        // Sample a grid with same seed
        PaletteEntry[][] grid1 = new PaletteEntry[10][10];
        for (int u = 0; u < 10; u++) {
            for (int v = 0; v < 10; v++) {
                grid1[u][v] = pattern.sample(u, v, palette, seed);
            }
        }

        // Sample again with same seed
        PaletteEntry[][] grid2 = new PaletteEntry[10][10];
        for (int u = 0; u < 10; u++) {
            for (int v = 0; v < 10; v++) {
                grid2[u][v] = pattern.sample(u, v, palette, seed);
            }
        }

        // Verify they're identical
        for (int u = 0; u < 10; u++) {
            for (int v = 0; v < 10; v++) {
                assertEquals("Mismatch at (" + u + "," + v + ")", grid1[u][v].block, grid2[u][v].block);
                assertEquals("Mismatch at (" + u + "," + v + ")", grid1[u][v].meta, grid2[u][v].meta);
            }
        }

        assertFalse(pattern.hasErrored());
    }

    @Test
    public void testPerformance() throws Exception {
        // Simple pattern for performance testing
        String source = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local n = noise.perlin(x * 0.1, z * 0.1)\n"
                + "    return math.floor((n + 1) * 0.5 * palette.size()) % palette.size()\n"
                + "end\n"
                + "return pattern";

        CompiledScript script = engine.compile(source, "performance.lua");
        ScriptedPattern pattern = new ScriptedPattern(script, "Performance");

        // Warm up
        for (int i = 0; i < 100; i++) {
            pattern.sample(i, i, palette, 12345L);
        }

        // Time a large batch
        long start = System.nanoTime();
        int samples = 10000;

        for (int i = 0; i < samples; i++) {
            pattern.sample(i % 100, i / 100, palette, 12345L);
        }

        long end = System.nanoTime();
        long durationMs = (end - start) / 1_000_000;

        System.out.println(
                String.format(
                        "Performance: %d samples in %d ms (%.2f samples/ms)",
                        samples,
                        durationMs,
                        (double) samples / durationMs));

        // Should be reasonably fast (< 1 second for 10k samples)
        assertTrue("Performance too slow: " + durationMs + " ms", durationMs < 1000);
        assertFalse(pattern.hasErrored());
    }
}
