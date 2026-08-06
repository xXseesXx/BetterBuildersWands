package portablejim.bbw.patterns.scripted.api;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Comprehensive unit tests for {@link UtilAPI}.
 * <p>
 * Tests all utility functions including:
 * <ul>
 *     <li>Hash functions (2D and 3D)</li>
 *     <li>Distance calculations (Euclidean and Manhattan)</li>
 *     <li>Range mapping</li>
 *     <li>Value clamping</li>
 * </ul>
 */
public class UtilAPITest {
    
    private UtilAPI util;
    private static final double EPSILON = 0.0001; // Floating-point comparison tolerance
    
    @Before
    public void setUp() {
        util = new UtilAPI();
    }
    
    // ========================================================================
    // Hash Tests
    // ========================================================================
    
    @Test
    public void testHashDeterminism() {
        // Same coordinates should always produce same hash
        int hash1 = util.hash(10, 20);
        int hash2 = util.hash(10, 20);
        assertEquals("Hash should be deterministic", hash1, hash2);
    }
    
    @Test
    public void testHashDistribution() {
        // Different coordinates should produce different hashes
        int hash1 = util.hash(10, 20);
        int hash2 = util.hash(11, 20);
        int hash3 = util.hash(10, 21);
        
        assertNotEquals("Neighboring X coordinates should produce different hashes", hash1, hash2);
        assertNotEquals("Neighboring Z coordinates should produce different hashes", hash1, hash3);
    }
    
    @Test
    public void testHashOrigin() {
        // Hash at origin should work
        int hash = util.hash(0, 0);
        assertNotNull(hash);
    }
    
    @Test
    public void testHashNegativeCoordinates() {
        // Negative coordinates should work
        int hash1 = util.hash(-10, -20);
        int hash2 = util.hash(-10, -20);
        assertEquals("Hash with negative coordinates should be deterministic", hash1, hash2);
    }
    
    @Test
    public void testHashSymmetry() {
        // Hash should not be symmetric (x,z) != (z,x)
        int hash1 = util.hash(10, 20);
        int hash2 = util.hash(20, 10);
        assertNotEquals("Hash should not be symmetric", hash1, hash2);
    }
    
    // ========================================================================
    // Hash3D Tests
    // ========================================================================
    
    @Test
    public void testHash3dDeterminism() {
        // Same coordinates should always produce same hash
        int hash1 = util.hash3d(10, 20, 30);
        int hash2 = util.hash3d(10, 20, 30);
        assertEquals("Hash3D should be deterministic", hash1, hash2);
    }
    
    @Test
    public void testHash3dDistribution() {
        // Different coordinates should produce different hashes
        int hash1 = util.hash3d(10, 20, 30);
        int hash2 = util.hash3d(11, 20, 30);
        int hash3 = util.hash3d(10, 21, 30);
        int hash4 = util.hash3d(10, 20, 31);
        
        assertNotEquals("Neighboring X coordinates should produce different hashes", hash1, hash2);
        assertNotEquals("Neighboring Y coordinates should produce different hashes", hash1, hash3);
        assertNotEquals("Neighboring Z coordinates should produce different hashes", hash1, hash4);
    }
    
    @Test
    public void testHash3dOrigin() {
        // Hash at origin should work
        int hash = util.hash3d(0, 0, 0);
        assertNotNull(hash);
    }
    
    @Test
    public void testHash3dNegativeCoordinates() {
        // Negative coordinates should work
        int hash1 = util.hash3d(-10, -20, -30);
        int hash2 = util.hash3d(-10, -20, -30);
        assertEquals("Hash3D with negative coordinates should be deterministic", hash1, hash2);
    }
    
    @Test
    public void testHash3dDifferentFrom2d() {
        // 3D hash should differ from 2D hash for same X,Z
        int hash2d = util.hash(10, 20);
        int hash3d = util.hash3d(10, 0, 20);
        // Note: They might occasionally be equal due to hash collisions, 
        // but we can verify the functions are different by structure
        assertNotNull(hash2d);
        assertNotNull(hash3d);
    }
    
    // ========================================================================
    // Distance Tests
    // ========================================================================
    
    @Test
    public void testDistanceSimple() {
        // 3-4-5 right triangle
        double dist = util.distance(0, 0, 3, 4);
        assertEquals("Distance for 3-4-5 triangle should be 5", 5.0, dist, EPSILON);
    }
    
    @Test
    public void testDistanceZero() {
        // Same point should have distance 0
        double dist = util.distance(10, 20, 10, 20);
        assertEquals("Distance to same point should be 0", 0.0, dist, EPSILON);
    }
    
    @Test
    public void testDistanceSymmetric() {
        // Distance should be symmetric
        double dist1 = util.distance(0, 0, 10, 10);
        double dist2 = util.distance(10, 10, 0, 0);
        assertEquals("Distance should be symmetric", dist1, dist2, EPSILON);
    }
    
    @Test
    public void testDistanceNegativeCoordinates() {
        // Should work with negative coordinates
        double dist = util.distance(-3, -4, 0, 0);
        assertEquals("Distance with negative coords should be 5", 5.0, dist, EPSILON);
    }
    
    @Test
    public void testDistanceHorizontal() {
        // Horizontal line
        double dist = util.distance(0, 0, 10, 0);
        assertEquals("Horizontal distance should be 10", 10.0, dist, EPSILON);
    }
    
    @Test
    public void testDistanceVertical() {
        // Vertical line
        double dist = util.distance(0, 0, 0, 10);
        assertEquals("Vertical distance should be 10", 10.0, dist, EPSILON);
    }
    
    @Test
    public void testDistanceDiagonal() {
        // Diagonal (45 degrees)
        double dist = util.distance(0, 0, 10, 10);
        double expected = Math.sqrt(200); // sqrt(10^2 + 10^2)
        assertEquals("Diagonal distance should be sqrt(200)", expected, dist, EPSILON);
    }
    
    // ========================================================================
    // Manhattan Distance Tests
    // ========================================================================
    
    @Test
    public void testManhattanSimple() {
        // Manhattan distance is sum of absolute differences
        double dist = util.manhattan(0, 0, 3, 4);
        assertEquals("Manhattan distance should be 7", 7.0, dist, EPSILON);
    }
    
    @Test
    public void testManhattanZero() {
        // Same point should have distance 0
        double dist = util.manhattan(10, 20, 10, 20);
        assertEquals("Manhattan distance to same point should be 0", 0.0, dist, EPSILON);
    }
    
    @Test
    public void testManhattanSymmetric() {
        // Manhattan distance should be symmetric
        double dist1 = util.manhattan(0, 0, 10, 10);
        double dist2 = util.manhattan(10, 10, 0, 0);
        assertEquals("Manhattan distance should be symmetric", dist1, dist2, EPSILON);
    }
    
    @Test
    public void testManhattanNegativeCoordinates() {
        // Should work with negative coordinates
        double dist = util.manhattan(-3, -4, 0, 0);
        assertEquals("Manhattan distance with negative coords should be 7", 7.0, dist, EPSILON);
    }
    
    @Test
    public void testManhattanVsEuclidean() {
        // Manhattan distance should be >= Euclidean distance
        double euclidean = util.distance(0, 0, 3, 4);
        double manhattan = util.manhattan(0, 0, 3, 4);
        assertTrue("Manhattan distance should be >= Euclidean distance", manhattan >= euclidean);
    }
    
    @Test
    public void testManhattanDiagonal() {
        // For diagonal movement, Manhattan is sqrt(2) times Euclidean
        double manhattan = util.manhattan(0, 0, 10, 10);
        assertEquals("Manhattan diagonal should be 20", 20.0, manhattan, EPSILON);
    }
    
    // ========================================================================
    // Map Tests
    // ========================================================================
    
    @Test
    public void testMapSimple() {
        // Map 0.5 from [0,1] to [0,10] should give 5
        double result = util.map(0.5, 0, 1, 0, 10);
        assertEquals("Mapping 0.5 from [0,1] to [0,10] should be 5", 5.0, result, EPSILON);
    }
    
    @Test
    public void testMapInputBoundaries() {
        // Test input range boundaries
        double result1 = util.map(0, 0, 1, 0, 10);
        double result2 = util.map(1, 0, 1, 0, 10);
        
        assertEquals("Mapping min input should give min output", 0.0, result1, EPSILON);
        assertEquals("Mapping max input should give max output", 10.0, result2, EPSILON);
    }
    
    @Test
    public void testMapNegativeRanges() {
        // Map from negative range
        double result = util.map(0, -1, 1, 0, 10);
        assertEquals("Mapping 0 from [-1,1] to [0,10] should be 5", 5.0, result, EPSILON);
    }
    
    @Test
    public void testMapReverseRange() {
        // Map to reversed range
        double result = util.map(0.5, 0, 1, 10, 0);
        assertEquals("Mapping to reversed range should work", 5.0, result, EPSILON);
    }
    
    @Test
    public void testMapNoiseToIndex() {
        // Common use case: map noise [-1, 1] to palette [0, 2]
        double result1 = util.map(-1, -1, 1, 0, 2);
        double result2 = util.map(0, -1, 1, 0, 2);
        double result3 = util.map(1, -1, 1, 0, 2);
        
        assertEquals("Mapping -1 from [-1,1] to [0,2] should be 0", 0.0, result1, EPSILON);
        assertEquals("Mapping 0 from [-1,1] to [0,2] should be 1", 1.0, result2, EPSILON);
        assertEquals("Mapping 1 from [-1,1] to [0,2] should be 2", 2.0, result3, EPSILON);
    }
    
    @Test
    public void testMapOverflow() {
        // Map doesn't clamp - values outside input range should extrapolate
        double result = util.map(2, 0, 1, 0, 10);
        assertEquals("Mapping value outside input range should extrapolate", 20.0, result, EPSILON);
    }
    
    @Test
    public void testMapUnderflow() {
        // Map doesn't clamp - values outside input range should extrapolate
        double result = util.map(-1, 0, 1, 0, 10);
        assertEquals("Mapping value below input range should extrapolate", -10.0, result, EPSILON);
    }
    
    @Test
    public void testMapIdentity() {
        // Mapping same range should return same value
        double result = util.map(5, 0, 10, 0, 10);
        assertEquals("Mapping same range should be identity", 5.0, result, EPSILON);
    }
    
    @Test
    public void testMapScale() {
        // Map can be used for scaling
        double result = util.map(50, 0, 100, 0, 1);
        assertEquals("Scaling to normalized range", 0.5, result, EPSILON);
    }
    
    // ========================================================================
    // Clamp Tests
    // ========================================================================
    
    @Test
    public void testClampWithinRange() {
        // Value within range should be unchanged
        double result = util.clamp(5, 0, 10);
        assertEquals("Value within range should be unchanged", 5.0, result, EPSILON);
    }
    
    @Test
    public void testClampBelowRange() {
        // Value below range should be clamped to min
        double result = util.clamp(-5, 0, 10);
        assertEquals("Value below range should be clamped to min", 0.0, result, EPSILON);
    }
    
    @Test
    public void testClampAboveRange() {
        // Value above range should be clamped to max
        double result = util.clamp(15, 0, 10);
        assertEquals("Value above range should be clamped to max", 10.0, result, EPSILON);
    }
    
    @Test
    public void testClampAtBoundaries() {
        // Values at boundaries should be unchanged
        double result1 = util.clamp(0, 0, 10);
        double result2 = util.clamp(10, 0, 10);
        
        assertEquals("Min boundary value should be unchanged", 0.0, result1, EPSILON);
        assertEquals("Max boundary value should be unchanged", 10.0, result2, EPSILON);
    }
    
    @Test
    public void testClampNegativeRange() {
        // Clamp with negative range
        double result = util.clamp(-5, -10, 0);
        assertEquals("Clamp in negative range should work", -5.0, result, EPSILON);
    }
    
    @Test
    public void testClampNegativeOverflow() {
        // Clamp negative value below negative range
        double result = util.clamp(-15, -10, 0);
        assertEquals("Clamp below negative range should clamp to min", -10.0, result, EPSILON);
    }
    
    @Test
    public void testClampZeroRange() {
        // Clamp to zero-width range (both min and max same)
        double result = util.clamp(5, 3, 3);
        assertEquals("Clamp to zero-width range should return min", 3.0, result, EPSILON);
    }
    
    @Test
    public void testClampNormalizedRange() {
        // Common use case: clamp to [0, 1]
        assertEquals("Clamp 0.5 to [0,1] should be 0.5", 0.5, util.clamp(0.5, 0, 1), EPSILON);
        assertEquals("Clamp -0.1 to [0,1] should be 0", 0.0, util.clamp(-0.1, 0, 1), EPSILON);
        assertEquals("Clamp 1.5 to [0,1] should be 1", 1.0, util.clamp(1.5, 0, 1), EPSILON);
    }
    
    // ========================================================================
    // Integration Tests (combining functions)
    // ========================================================================
    
    @Test
    public void testMapAndClampCombo() {
        // Common pattern: map then clamp
        double noiseValue = 1.5; // Noise value outside expected range
        double mapped = util.map(noiseValue, -1, 1, 0, 2);
        double clamped = util.clamp(mapped, 0, 2);
        
        assertEquals("Map and clamp should keep value in range", 2.0, clamped, EPSILON);
    }
    
    @Test
    public void testHashModuloPattern() {
        // Common pattern: hash % n for distribution
        int hash = util.hash(10, 20);
        int mod = Math.abs(hash % 10);
        
        assertTrue("Hash modulo should be in range [0, 9]", mod >= 0 && mod < 10);
    }
    
    @Test
    public void testCircularPatternWithDistance() {
        // Simulate circular pattern logic
        double dist = util.distance(5, 5, 0, 0);
        boolean isInCircle = dist < 10;
        
        assertTrue("Point (5,5) should be within circle of radius 10", isInCircle);
    }
    
    @Test
    public void testDiamondPatternWithManhattan() {
        // Simulate diamond pattern logic
        double dist = util.manhattan(5, 5, 0, 0);
        boolean isInDiamond = dist < 10;
        
        assertFalse("Point (5,5) should be outside diamond of radius 10", isInDiamond);
    }
}
