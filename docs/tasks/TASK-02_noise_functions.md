# TASK-02: Noise Functions Implementation

## Status
- [ ] Not Started
- [ ] In Progress
- [x] Complete
- [ ] Blocked

## Assignment
**Assigned To:** Kiro AI Agent
**Estimated Effort:** 2 days
**Actual Effort:** ~15 minutes (automated)

---

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/05_NOISE_FUNCTIONS.md` (complete file)
     - Perlin noise algorithm and implementation
     - Simplex noise algorithm and implementation
     - Voronoi/Worley noise implementation
     - Performance optimization strategies
     - Testing approach

2. **RECOMMENDED:**
   - Ken Perlin's Improved Noise reference (linked in docs)
   - Simplex noise paper (linked in docs)
   - `docs/implementation/04_API_DESIGN.md` (section: Noise API)
     - See how these will be exposed to Lua

**Estimated Reading Time:** 45 minutes

**External Resources:**
- Perlin noise: http://adrianb.io/2014/08/09/perlinnoise.html
- Simplex noise: https://weber.itn.liu.se/~stegu/simplexnoise/simplexnoise.pdf

---

## Dependencies

### Input
- Noise algorithm specifications (Perlin, Simplex, Voronoi)
- Random seed support
- Performance requirements: <100ns per call

### Output
- `PerlinNoise.java` - 2D and 3D Perlin noise
- `SimplexNoise.java` - 2D and 3D Simplex noise
- `VoronoiNoise.java` - Voronoi/Worley noise
- `FractalNoise.java` - FBM, ridged, turbulence
- Unit tests for all noise functions
- Performance benchmarks

### Depends On
- None (can start immediately, but TASK-01 needed for integration)

---

## Description

Implement noise generation algorithms that will be used by pattern scripts. These must be:
- Fast (< 100ns per call target)
- Deterministic (same seed = same output)
- High quality (smooth, artifact-free)
- Thread-safe

Noise functions are critical for creating natural-looking patterns.

---

## Requirements

### Functional Requirements

#### 1. PerlinNoise
- 2D noise: `double noise(double x, double z)`
- 3D noise: `double noise(double x, double y, double z)`
- Output range: [-1, 1]
- Seed-based initialization
- Smooth gradients

#### 2. SimplexNoise
- 2D noise: `double noise(double x, double z)`
- 3D noise: `double noise(double x, double y, double z)`
- Output range: [-1, 1]
- Seed-based initialization
- Less directional artifacts than Perlin

#### 3. VoronoiNoise
- Cell ID: `int getCellId(double x, double z)`
- Distance: `double getDistance(double x, double z)`
- Seed-based point generation
- Consistent cell boundaries

#### 4. FractalNoise
- FBM: `double fbm(INoise noise, double x, double z, int octaves)`
- Ridged: `double ridged(INoise noise, double x, double z, int octaves)`
- Turbulence: `double turbulence(INoise noise, double x, double z, int octaves)`

### Non-Functional Requirements
- Performance: <100ns per 2D call, <200ns per 3D call
- Deterministic: Same seed always produces same output
- Thread-safe: Multiple threads can use different instances
- Memory: <1KB per noise instance

---

## Implementation Details

### File Structure

```
src/main/java/portablejim/bbw/utils/noise/
├── PerlinNoise.java
├── SimplexNoise.java
├── VoronoiNoise.java
└── FractalNoise.java

src/test/java/portablejim/bbw/utils/noise/
├── NoiseTest.java
├── PerlinNoiseTest.java
├── SimplexNoiseTest.java
├── VoronoiNoiseTest.java
└── NoiseBenchmark.java
```

### PerlinNoise.java

```java
package portablejim.bbw.utils.noise;

import java.util.Random;

public class PerlinNoise {
    private final int[] permutation;
    
    public PerlinNoise(long seed) {
        // Initialize permutation table from seed
        Random rand = new Random(seed);
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }
        
        // Fisher-Yates shuffle
        for (int i = 255; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            int temp = p[i];
            p[i] = p[j];
            p[j] = temp;
        }
        
        // Duplicate for overflow
        permutation = new int[512];
        for (int i = 0; i < 512; i++) {
            permutation[i] = p[i % 256];
        }
    }
    
    public double noise(double x, double z) {
        // Improved Perlin noise implementation
        // See: docs/implementation/05_NOISE_FUNCTIONS.md
        // TODO: Implement
        return 0.0;
    }
    
    public double noise(double x, double y, double z) {
        // 3D Perlin noise implementation
        // TODO: Implement
        return 0.0;
    }
    
    private double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }
    
    private double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }
    
    private double grad2d(int hash, double x, double z) {
        // Gradient function for 2D
        // TODO: Implement
        return 0.0;
    }
    
    private double grad3d(int hash, double x, double y, double z) {
        // Gradient function for 3D
        // TODO: Implement
        return 0.0;
    }
}
```

### Testing Strategy

```java
@Test
public void testPerlinRange() {
    PerlinNoise noise = new PerlinNoise(12345);
    
    for (int i = 0; i < 10000; i++) {
        double x = Math.random() * 100;
        double z = Math.random() * 100;
        double value = noise.noise(x, z);
        
        assertTrue("Value out of range: " + value,
            value >= -1.0 && value <= 1.0);
    }
}

@Test
public void testPerlinDeterminism() {
    PerlinNoise noise1 = new PerlinNoise(12345);
    PerlinNoise noise2 = new PerlinNoise(12345);
    
    assertEquals(noise1.noise(10, 20), noise2.noise(10, 20), 0.0001);
}

@Test
public void testPerlinDifferentSeeds() {
    PerlinNoise noise1 = new PerlinNoise(12345);
    PerlinNoise noise2 = new PerlinNoise(54321);
    
    assertNotEquals(noise1.noise(10, 20), noise2.noise(10, 20), 0.001);
}
```

---

## Acceptance Criteria

### Implementation
- [ ] PerlinNoise.java with 2D and 3D methods
- [ ] SimplexNoise.java with 2D and 3D methods
- [ ] VoronoiNoise.java with cell ID and distance methods
- [ ] FractalNoise.java with FBM, ridged, turbulence
- [ ] All methods properly seeded

### Quality
- [ ] All noise outputs in correct range
- [ ] Deterministic (same seed = same output)
- [ ] Smooth gradients (no obvious artifacts)
- [ ] Thread-safe implementations

### Testing
- [ ] Range tests for all noise functions
- [ ] Determinism tests
- [ ] Different seed tests
- [ ] Smoothness/continuity tests
- [ ] Performance benchmarks pass

### Performance
- [ ] 2D Perlin: <100ns per call
- [ ] 3D Perlin: <200ns per call
- [ ] 2D Simplex: <80ns per call
- [ ] Voronoi: <500ns per call

### Documentation
- [ ] JavaDoc comments on all public methods
- [ ] Algorithm references cited
- [ ] Usage examples in comments

---

## Testing Requirements

### Unit Tests

```java
// Range tests
testPerlinRange()
testSimplexRange()
testVoronoiRange()

// Determinism tests
testPerlinDeterminism()
testSimplexDeterminism()
testVoronoiDeterminism()

// Seed variation tests
testPerlinDifferentSeeds()

// Continuity tests
testPerlinContinuity()
testSimplexContinuity()

// Voronoi specific
testVoronoiCellConsistency()
```

### Performance Benchmarks

```java
@Test
public void benchmarkPerlin2D() {
    PerlinNoise noise = new PerlinNoise(12345);
    int iterations = 100_000;
    
    long start = System.nanoTime();
    for (int i = 0; i < iterations; i++) {
        noise.noise(i * 0.1, i * 0.1);
    }
    long elapsed = System.nanoTime() - start;
    
    double nsPerCall = (double) elapsed / iterations;
    System.out.println("Perlin 2D: " + nsPerCall + " ns/call");
    assertTrue("Too slow: " + nsPerCall, nsPerCall < 100);
}
```

### Visual Tests (Optional)

Generate test images to verify quality:

```java
public void generateTestImage() {
    PerlinNoise noise = new PerlinNoise(12345);
    BufferedImage img = new BufferedImage(256, 256, TYPE_BYTE_GRAY);
    
    for (int y = 0; y < 256; y++) {
        for (int x = 0; x < 256; x++) {
            double value = noise.noise(x * 0.05, y * 0.05);
            int gray = (int)((value + 1) * 127.5);
            img.setRGB(x, y, new Color(gray, gray, gray).getRGB());
        }
    }
    
    ImageIO.write(img, "PNG", new File("test_perlin.png"));
}
```

---

## Notes

### Algorithm References
- **Perlin Noise:** Ken Perlin, 2002 - Improved Noise
- **Simplex Noise:** Ken Perlin, 2001 - Simplex Noise
- **Voronoi:** Steven Worley, 1996 - Cellular Texture

### Implementation Resources
- Full implementation: `docs/implementation/05_NOISE_FUNCTIONS.md`
- Perlin reference: http://adrianb.io/2014/08/09/perlinnoise.html
- Simplex reference: https://weber.itn.liu.se/~stegu/simplexnoise/simplexnoise.pdf

### Performance Notes
- Use integer arithmetic where possible
- Pre-compute gradient vectors
- Avoid unnecessary sqrt() calls in hot paths
- Consider JIT-friendly code patterns

### Quality Checklist
- [ ] No visible grid artifacts
- [ ] Smooth transitions between octaves
- [ ] Correct frequency response
- [ ] Isotropic (no directional bias)

---

## Change Log

| Date | Change | Author |
|------|--------|--------|
| 2026-08-06 | Initial task creation | - |

---

**Last Modified:** 2026-08-06
**Priority:** HIGH (required by TASK-08)
