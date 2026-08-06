package portablejim.bbw.patterns.scripted.api;

import net.minecraft.init.Blocks;
import org.junit.Before;
import org.junit.Test;
import portablejim.bbw.core.pattern.PaletteEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Comprehensive unit tests for {@link PaletteAPI}.
 * <p>
 * Tests all palette API methods including:
 * <ul>
 *     <li>Size queries</li>
 *     <li>Weight retrieval</li>
 *     <li>Weighted random selection</li>
 *     <li>Edge cases and error handling</li>
 *     <li>Determinism and immutability</li>
 * </ul>
 */
public class PaletteAPITest {
    
    private static final long TEST_SEED = 123456789L;
    
    /**
     * Creates a simple palette with uniform weights.
     */
    private PaletteAPI createUniformPalette(int size, int weight) {
        List<PaletteEntry> entries = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            entries.add(new PaletteEntry(Blocks.stone, i, (float) weight));
        }
        return new PaletteAPI(entries, TEST_SEED);
    }
    
    /**
     * Creates a palette with specified weights.
     */
    private PaletteAPI createWeightedPalette(int... weights) {
        List<PaletteEntry> entries = new ArrayList<>();
        for (int i = 0; i < weights.length; i++) {
            entries.add(new PaletteEntry(Blocks.stone, i, (float) weights[i]));
        }
        return new PaletteAPI(entries, TEST_SEED);
    }
    
    // ========================================================================
    // Constructor Tests
    // ========================================================================
    
    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullEntries() {
        new PaletteAPI(null, TEST_SEED);
    }
    
    @Test(expected = IllegalArgumentException.class)
    public void testConstructorEmptyEntries() {
        new PaletteAPI(new ArrayList<>(), TEST_SEED);
    }
    
    @Test
    public void testConstructorValidEntries() {
        List<PaletteEntry> entries = Arrays.asList(
            new PaletteEntry(Blocks.stone, 0, 10.0f),
            new PaletteEntry(Blocks.dirt, 0, 20.0f)
        );
        PaletteAPI palette = new PaletteAPI(entries, TEST_SEED);
        assertNotNull("Palette should be created successfully", palette);
        assertEquals("Palette should have correct size", 2, palette.size());
    }
    
    // ========================================================================
    // Size Tests
    // ========================================================================
    
    @Test
    public void testSizeSingleEntry() {
        PaletteAPI palette = createUniformPalette(1, 64);
        assertEquals("Single entry palette should have size 1", 1, palette.size());
    }
    
    @Test
    public void testSizeMultipleEntries() {
        PaletteAPI palette = createUniformPalette(5, 32);
        assertEquals("Palette should have correct size", 5, palette.size());
    }
    
    @Test
    public void testSizeLargePalette() {
        PaletteAPI palette = createUniformPalette(27, 16); // Full hotbar + inventory row
        assertEquals("Large palette should have correct size", 27, palette.size());
    }
    
    // ========================================================================
    // GetWeight Tests
    // ========================================================================
    
    @Test
    public void testGetWeightValidIndex() {
        PaletteAPI palette = createWeightedPalette(10, 20, 30);
        
        assertEquals("Slot 0 should have weight 10", 10, palette.getWeight(0));
        assertEquals("Slot 1 should have weight 20", 20, palette.getWeight(1));
        assertEquals("Slot 2 should have weight 30", 30, palette.getWeight(2));
    }
    
    @Test
    public void testGetWeightFirstSlot() {
        PaletteAPI palette = createWeightedPalette(64, 32, 16);
        assertEquals("First slot should have correct weight", 64, palette.getWeight(0));
    }
    
    @Test
    public void testGetWeightLastSlot() {
        PaletteAPI palette = createWeightedPalette(64, 32, 16);
        assertEquals("Last slot should have correct weight", 16, palette.getWeight(2));
    }
    
    @Test
    public void testGetWeightNegativeIndex() {
        PaletteAPI palette = createWeightedPalette(10, 20, 30);
        assertEquals("Negative index should return 0", 0, palette.getWeight(-1));
    }
    
    @Test
    public void testGetWeightIndexTooLarge() {
        PaletteAPI palette = createWeightedPalette(10, 20, 30);
        assertEquals("Index >= size should return 0", 0, palette.getWeight(3));
        assertEquals("Large index should return 0", 0, palette.getWeight(100));
    }
    
    @Test
    public void testGetWeightZeroWeight() {
        PaletteAPI palette = createWeightedPalette(10, 0, 30);
        assertEquals("Slot with zero weight should return 0", 0, palette.getWeight(1));
    }
    
    @Test
    public void testGetWeightAllZeroWeights() {
        PaletteAPI palette = createWeightedPalette(0, 0, 0);
        assertEquals("All zero weights, slot 0 should be 0", 0, palette.getWeight(0));
        assertEquals("All zero weights, slot 1 should be 0", 0, palette.getWeight(1));
        assertEquals("All zero weights, slot 2 should be 0", 0, palette.getWeight(2));
    }
    
    @Test
    public void testGetWeightMaxStackSize() {
        PaletteAPI palette = createWeightedPalette(64);
        assertEquals("Max stack size should be 64", 64, palette.getWeight(0));
    }
    
    // ========================================================================
    // PickWeighted Tests - Basic Functionality
    // ========================================================================
    
    @Test
    public void testPickWeightedSingleEntry() {
        PaletteAPI palette = createWeightedPalette(64);
        
        // With only one entry, should always return 0
        for (int i = 0; i < 10; i++) {
            assertEquals("Single entry should always return index 0", 0, palette.pickWeighted());
        }
    }
    
    @Test
    public void testPickWeightedReturnsValidIndex() {
        PaletteAPI palette = createWeightedPalette(10, 20, 30);
        
        // Pick 100 times, all should be valid indices
        for (int i = 0; i < 100; i++) {
            int index = palette.pickWeighted();
            assertTrue("Index should be >= 0", index >= 0);
            assertTrue("Index should be < size", index < palette.size());
        }
    }
    
    @Test
    public void testPickWeightedEqualWeights() {
        PaletteAPI palette = createWeightedPalette(25, 25, 25, 25);
        
        int[] counts = new int[4];
        int iterations = 10000;
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Each should be approximately 25% (2500 out of 10000)
        // Allow 10% deviation (250 counts) for statistical variance
        for (int i = 0; i < 4; i++) {
            int expected = iterations / 4;
            int deviation = Math.abs(counts[i] - expected);
            assertTrue("Count " + i + " should be ~" + expected + " but was " + counts[i],
                    deviation < expected * 0.1);
        }
    }
    
    @Test
    public void testPickWeightedSkewedWeights() {
        PaletteAPI palette = createWeightedPalette(80, 20);
        
        int[] counts = new int[2];
        int iterations = 10000;
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Should be ~80% index 0, ~20% index 1
        // 80% of 10000 = 8000, allow 5% deviation = 400
        assertTrue("Count[0] should be ~8000 but was " + counts[0],
                Math.abs(counts[0] - 8000) < 400);
        assertTrue("Count[1] should be ~2000 but was " + counts[1],
                Math.abs(counts[1] - 2000) < 400);
    }
    
    @Test
    public void testPickWeightedHighlySkewed() {
        PaletteAPI palette = createWeightedPalette(95, 5);
        
        int[] counts = new int[2];
        int iterations = 10000;
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Should be ~95% index 0, ~5% index 1
        assertTrue("Count[0] should be ~9500 but was " + counts[0],
                Math.abs(counts[0] - 9500) < 500);
        assertTrue("Count[1] should be ~500 but was " + counts[1],
                Math.abs(counts[1] - 500) < 250);
    }
    
    @Test
    public void testPickWeightedThreeWayDistribution() {
        PaletteAPI palette = createWeightedPalette(50, 30, 20);
        
        int[] counts = new int[3];
        int iterations = 10000;
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Should be 50%, 30%, 20%
        assertTrue("Count[0] should be ~5000 but was " + counts[0],
                Math.abs(counts[0] - 5000) < 300);
        assertTrue("Count[1] should be ~3000 but was " + counts[1],
                Math.abs(counts[1] - 3000) < 300);
        assertTrue("Count[2] should be ~2000 but was " + counts[2],
                Math.abs(counts[2] - 2000) < 300);
    }
    
    // ========================================================================
    // PickWeighted Tests - Edge Cases
    // ========================================================================
    
    @Test
    public void testPickWeightedWithZeroWeight() {
        PaletteAPI palette = createWeightedPalette(50, 0, 50);
        
        int[] counts = new int[3];
        int iterations = 1000;
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Slot 1 has zero weight, should never be selected
        assertEquals("Zero weight slot should never be selected", 0, counts[1]);
        
        // Slots 0 and 2 should be approximately equal (~50% each)
        assertTrue("Count[0] should be ~500 but was " + counts[0],
                Math.abs(counts[0] - 500) < 100);
        assertTrue("Count[2] should be ~500 but was " + counts[2],
                Math.abs(counts[2] - 500) < 100);
    }
    
    @Test
    public void testPickWeightedAllZeroWeights() {
        PaletteAPI palette = createWeightedPalette(0, 0, 0);
        
        // With all zero weights, should return 0 (first entry)
        for (int i = 0; i < 10; i++) {
            int result = palette.pickWeighted();
            assertTrue("With zero total weight, should return valid index", 
                    result >= 0 && result < palette.size());
        }
    }
    
    @Test
    public void testPickWeightedSingleNonZeroWeight() {
        PaletteAPI palette = createWeightedPalette(0, 0, 100, 0);
        
        // Only slot 2 has weight, should always return 2
        for (int i = 0; i < 100; i++) {
            assertEquals("Should always pick the only non-zero weight slot", 2, palette.pickWeighted());
        }
    }
    
    // ========================================================================
    // Determinism Tests
    // ========================================================================
    
    @Test
    public void testPickWeightedDeterministic() {
        long seed = 42L;
        
        // Create two palettes with same seed
        PaletteAPI palette2 = new PaletteAPI(
            Arrays.asList(
                new PaletteEntry(Blocks.stone, 0, 50.0f),
                new PaletteEntry(Blocks.dirt, 0, 50.0f)
            ),
            seed
        );
        
        PaletteAPI palette3 = new PaletteAPI(
            Arrays.asList(
                new PaletteEntry(Blocks.stone, 0, 50.0f),
                new PaletteEntry(Blocks.dirt, 0, 50.0f)
            ),
            seed
        );
        
        // Generate sequence from palette2
        int[] sequence2 = new int[20];
        for (int i = 0; i < 20; i++) {
            sequence2[i] = palette2.pickWeighted();
        }
        
        // Generate sequence from palette3 (same seed)
        int[] sequence3 = new int[20];
        for (int i = 0; i < 20; i++) {
            sequence3[i] = palette3.pickWeighted();
        }
        
        // Sequences should be identical
        assertArrayEquals("Same seed should produce same sequence", sequence2, sequence3);
    }
    
    @Test
    public void testDifferentSeedsDifferentResults() {
        long seed1 = 100L;
        long seed2 = 200L;
        
        List<PaletteEntry> entries = Arrays.asList(
            new PaletteEntry(Blocks.stone, 0, 50.0f),
            new PaletteEntry(Blocks.dirt, 0, 50.0f)
        );
        
        PaletteAPI palette1 = new PaletteAPI(entries, seed1);
        PaletteAPI palette2 = new PaletteAPI(entries, seed2);
        
        // Generate sequences
        int[] sequence1 = new int[20];
        int[] sequence2 = new int[20];
        
        for (int i = 0; i < 20; i++) {
            sequence1[i] = palette1.pickWeighted();
            sequence2[i] = palette2.pickWeighted();
        }
        
        // Sequences should be different (with very high probability)
        boolean different = false;
        for (int i = 0; i < 20; i++) {
            if (sequence1[i] != sequence2[i]) {
                different = true;
                break;
            }
        }
        assertTrue("Different seeds should produce different sequences", different);
    }
    
    // ========================================================================
    // Immutability Tests
    // ========================================================================
    
    @Test
    public void testPaletteIsImmutable() {
        List<PaletteEntry> entries = new ArrayList<>();
        entries.add(new PaletteEntry(Blocks.stone, 0, 10.0f));
        entries.add(new PaletteEntry(Blocks.dirt, 0, 20.0f));
        
        PaletteAPI palette = new PaletteAPI(entries, TEST_SEED);
        
        // Original size
        assertEquals("Initial size should be 2", 2, palette.size());
        
        // Try to modify original list (shouldn't affect palette)
        entries.add(new PaletteEntry(Blocks.cobblestone, 0, 30.0f));
        
        // Palette size should be unchanged
        assertEquals("Palette should be immutable", 2, palette.size());
    }
    
    // ========================================================================
    // Integration Tests
    // ========================================================================
    
    @Test
    public void testGetTotalWeight() {
        PaletteAPI palette = createWeightedPalette(10, 20, 30);
        assertEquals("Total weight should be sum of all weights", 60, palette.getTotalWeight());
    }
    
    @Test
    public void testGetTotalWeightZero() {
        PaletteAPI palette = createWeightedPalette(0, 0);
        // Total weight should be at least 1 to avoid division by zero
        assertTrue("Total weight should be at least 1", palette.getTotalWeight() >= 1);
    }
    
    @Test
    public void testRealWorldScenario() {
        // Simulate real wand palette: Stone (full stack), Cobble (half stack), Andesite (few)
        PaletteAPI palette = createWeightedPalette(64, 32, 8);
        
        assertEquals("Should have 3 slots", 3, palette.size());
        assertEquals("Stone weight should be 64", 64, palette.getWeight(0));
        assertEquals("Cobble weight should be 32", 32, palette.getWeight(1));
        assertEquals("Andesite weight should be 8", 8, palette.getWeight(2));
        assertEquals("Total weight should be 104", 104, palette.getTotalWeight());
        
        // Test distribution
        int[] counts = new int[3];
        int iterations = 10400; // 100x total weight for good distribution
        
        for (int i = 0; i < iterations; i++) {
            counts[palette.pickWeighted()]++;
        }
        
        // Stone should be ~61.5% (6400)
        // Cobble should be ~30.8% (3200)
        // Andesite should be ~7.7% (800)
        assertTrue("Stone should be dominant", counts[0] > counts[1] && counts[0] > counts[2]);
        assertTrue("Cobble should be second", counts[1] > counts[2]);
    }
}
