package portablejim.bbw.core.pattern;

import static org.junit.Assert.*;

import org.junit.Test;

/**
 * Unit tests for pattern data structures. Note: Tests that need actual Block instances are skipped since they require
 * MC runtime.
 */
public class PatternDataStructuresTest {

    // Block tests skipped - require MC runtime

    @Test
    public void testPaletteEntry_gapEntry() {
        PaletteEntry gap = PaletteEntry.gap();

        assertTrue(gap.isGap);
        assertNull(gap.toBlockKey());

        // All gaps should be equal
        assertEquals(gap, PaletteEntry.GAP);
    }

    // Tests requiring actual Block instances are integration tests, not unit tests
    // They will be tested during actual gameplay

    @Test(expected = IllegalArgumentException.class)
    public void testGridPattern_invalidDimensions() {
        int[] cells = { 0, 1 };
        new GridPattern("invalid", 0, 2, cells); // width = 0
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGridPattern_mismatchedCellCount() {
        int[] cells = { 0, 1, 2 }; // 3 cells
        new GridPattern("invalid", 2, 2, cells); // expecting 4 cells
    }
}
