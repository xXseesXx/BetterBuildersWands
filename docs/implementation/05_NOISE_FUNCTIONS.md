# Noise Function Implementation

## Overview

Noise functions are essential for creating natural-looking patterns. We need:
- **Perlin Noise:** Classic smooth noise
- **Simplex Noise:** Improved Perlin with less directional artifacts
- **Voronoi/Worley:** Cellular patterns

---

## Perlin Noise

### Algorithm: Improved Perlin (Ken Perlin, 2002)

**Location:** `src/main/java/portablejim/bbw/utils/noise/PerlinNoise.java`

```java
package portablejim.bbw.utils.noise;

public class PerlinNoise {
    private final int[] permutation;
    
    public PerlinNoise(long seed) {
        // Initialize permutation table with seed
        Random rand = new Random(seed);
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }
        
        // Shuffle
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
    
    /**
     * 2D Perlin noise
     * @return value in range [-1, 1]
     */
    public double noise(double x, double z) {
        // Find unit grid cell
        int X = (int) Math.floor(x) & 255;
        int Z = (int) Math.floor(z) & 255;
        
        // Relative position in cell
        x -= Math.floor(x);
        z -= Math.floor(z);
        
        // Fade curves
        double u = fade(x);
        double v = fade(z);
        
        // Hash coordinates of 4 corners
        int aa = permutation[permutation[X] + Z];
        int ab = permutation[permutation[X] + Z + 1];
        int ba = permutation[permutation[X + 1] + Z];
        int bb = permutation[permutation[X + 1] + Z + 1];
        
        // Blend results from 4 corners
        double x1 = lerp(u, grad2d(aa, x, z), grad2d(ba, x - 1, z));
        double x2 = lerp(u, grad2d(ab, x, z - 1), grad2d(bb, x - 1, z - 1));
        
        return lerp(v, x1, x2);
    }
    
    /**
     * 3D Perlin noise
     * @return value in range [-1, 1]
     */
    public double noise(double x, double y, double z) {
        // Find unit cube
        int X = (int) Math.floor(x) & 255;
        int Y = (int) Math.floor(y) & 255;
        int Z = (int) Math.floor(z) & 255;
        
        // Relative position in cube
        x -= Math.floor(x);
        y -= Math.floor(y);
        z -= Math.floor(z);
        
        // Fade curves
        double u = fade(x);
        double v = fade(y);
        double w = fade(z);
        
        // Hash coordinates of 8 cube corners
        int a = permutation[X] + Y;
        int aa = permutation[a] + Z;
        int ab = permutation[a + 1] + Z;
        int b = permutation[X + 1] + Y;
        int ba = permutation[b] + Z;
        int bb = permutation[b + 1] + Z;
        
        // Blend results from 8 corners
        double x1 = lerp(u, grad3d(permutation[aa], x, y, z),
                            grad3d(permutation[ba], x - 1, y, z));
        double x2 = lerp(u, grad3d(permutation[ab], x, y - 1, z),
                            grad3d(permutation[bb], x - 1, y - 1, z));
        double y1 = lerp(v, x1, x2);
        
        x1 = lerp(u, grad3d(permutation[aa + 1], x, y, z - 1),
                     grad3d(permutation[ba + 1], x - 1, y, z - 1));
        x2 = lerp(u, grad3d(permutation[ab + 1], x, y - 1, z - 1),
                     grad3d(permutation[bb + 1], x - 1, y - 1, z - 1));
        double y2 = lerp(v, x1, x2);
        
        return lerp(w, y1, y2);
    }
    
    // Fade function: 6t^5 - 15t^4 + 10t^3
    private double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }
    
    // Linear interpolation
    private double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }
    
    // Gradient function for 2D
    private double grad2d(int hash, double x, double z) {
        int h = hash & 3;
        double u = (h & 1) == 0 ? x : z;
        double v = (h & 1) == 0 ? z : x;
        return ((h & 2) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
    
    // Gradient function for 3D
    private double grad3d(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
```

---

## Simplex Noise

### Algorithm: Simplex Noise (Ken Perlin, 2001)

**Location:** `src/main/java/portablejim/bbw/utils/noise/SimplexNoise.java`

```java
package portablejim.bbw.utils.noise;

public class SimplexNoise {
    private final int[] perm;
    
    // Simplex skewing factors
    private static final double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
    private static final double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;
    private static final double F3 = 1.0 / 3.0;
    private static final double G3 = 1.0 / 6.0;
    
    public SimplexNoise(long seed) {
        // Initialize permutation (same as Perlin)
        Random rand = new Random(seed);
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }
        
        for (int i = 255; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            int temp = p[i];
            p[i] = p[j];
            p[j] = temp;
        }
        
        perm = new int[512];
        for (int i = 0; i < 512; i++) {
            perm[i] = p[i % 256];
        }
    }
    
    /**
     * 2D Simplex noise
     * @return value in range [-1, 1]
     */
    public double noise(double x, double z) {
        double n0, n1, n2;
        
        // Skew input space to determine simplex cell
        double s = (x + z) * F2;
        int i = fastFloor(x + s);
        int j = fastFloor(z + s);
        
        double t = (i + j) * G2;
        double X0 = i - t;
        double Y0 = j - t;
        double x0 = x - X0;
        double y0 = z - Y0;
        
        // Determine which simplex we're in
        int i1, j1;
        if (x0 > y0) {
            i1 = 1; j1 = 0;
        } else {
            i1 = 0; j1 = 1;
        }
        
        // Offsets for corners
        double x1 = x0 - i1 + G2;
        double y1 = y0 - j1 + G2;
        double x2 = x0 - 1.0 + 2.0 * G2;
        double y2 = y0 - 1.0 + 2.0 * G2;
        
        // Hashed gradient indices
        int ii = i & 255;
        int jj = j & 255;
        int gi0 = perm[ii + perm[jj]] % 12;
        int gi1 = perm[ii + i1 + perm[jj + j1]] % 12;
        int gi2 = perm[ii + 1 + perm[jj + 1]] % 12;
        
        // Calculate contribution from three corners
        double t0 = 0.5 - x0*x0 - y0*y0;
        if (t0 < 0) {
            n0 = 0.0;
        } else {
            t0 *= t0;
            n0 = t0 * t0 * dot2d(gi0, x0, y0);
        }
        
        double t1 = 0.5 - x1*x1 - y1*y1;
        if (t1 < 0) {
            n1 = 0.0;
        } else {
            t1 *= t1;
            n1 = t1 * t1 * dot2d(gi1, x1, y1);
        }
        
        double t2 = 0.5 - x2*x2 - y2*y2;
        if (t2 < 0) {
            n2 = 0.0;
        } else {
            t2 *= t2;
            n2 = t2 * t2 * dot2d(gi2, x2, y2);
        }
        
        // Sum contributions and scale to [-1, 1]
        return 70.0 * (n0 + n1 + n2);
    }
    
    /**
     * 3D Simplex noise
     */
    public double noise(double x, double y, double z) {
        // Similar to 2D but with 4 corners instead of 3
        // (Implementation omitted for brevity - standard simplex 3D)
        // See: https://weber.itn.liu.se/~stegu/simplexnoise/simplexnoise.pdf
        return 0.0; // TODO: Implement full 3D simplex
    }
    
    private int fastFloor(double x) {
        int xi = (int) x;
        return x < xi ? xi - 1 : xi;
    }
    
    // Gradient vectors for 2D
    private static final int[][] grad2 = {
        {1,1}, {-1,1}, {1,-1}, {-1,-1},
        {1,0}, {-1,0}, {0,1}, {0,-1},
        {1,1}, {-1,1}, {1,-1}, {-1,-1}
    };
    
    private double dot2d(int g, double x, double y) {
        return grad2[g][0] * x + grad2[g][1] * y;
    }
}
```

---

## Voronoi / Worley Noise

### Algorithm: Worley Noise (Steven Worley, 1996)

**Location:** `src/main/java/portablejim/bbw/utils/noise/VoronoiNoise.java`

```java
package portablejim.bbw.utils.noise;

public class VoronoiNoise {
    private final long seed;
    private static final int POINTS_PER_CELL = 1;
    
    public VoronoiNoise(long seed) {
        this.seed = seed;
    }
    
    /**
     * Get ID of nearest Voronoi cell
     */
    public int getCellId(double x, double z) {
        // Find grid cell
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);
        
        double minDist = Double.MAX_VALUE;
        int nearestId = 0;
        
        // Check 3x3 neighborhood
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;
                
                // Generate point in this cell
                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);
                
                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();
                
                // Distance to point
                double dist = distance(x, z, px, pz);
                
                if (dist < minDist) {
                    minDist = dist;
                    nearestId = (int) (cellSeed & 0xFFFFFF);
                }
            }
        }
        
        return nearestId;
    }
    
    /**
     * Get distance to nearest Voronoi point
     * @return value in range [0, ~1.4] (normalized later)
     */
    public double getDistance(double x, double z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);
        
        double minDist = Double.MAX_VALUE;
        
        // Check 3x3 neighborhood
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = cellX + dx;
                int cz = cellZ + dz;
                
                long cellSeed = hash(cx, cz, seed);
                Random rand = new Random(cellSeed);
                
                double px = cx + rand.nextDouble();
                double pz = cz + rand.nextDouble();
                
                double dist = distance(x, z, px, pz);
                minDist = Math.min(minDist, dist);
            }
        }
        
        // Normalize to [0, 1] (assuming max distance ~1.4)
        return Math.min(1.0, minDist / 1.4);
    }
    
    private double distance(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return Math.sqrt(dx*dx + dz*dz);
    }
    
    private long hash(int x, int z, long seed) {
        long h = seed;
        h = h * 31 + x;
        h = h * 31 + z;
        h ^= h >> 16;
        h *= 0x85ebca6b;
        h ^= h >> 13;
        h *= 0xc2b2ae35;
        h ^= h >> 16;
        return h;
    }
}
```

---

## Fractal Noise Functions

### Fractal Brownian Motion (FBM)

```java
public class FractalNoise {
    
    public static double fbm(PerlinNoise noise, double x, double z, int octaves) {
        octaves = Math.max(1, Math.min(8, octaves));
        
        double result = 0;
        double amplitude = 1.0;
        double frequency = 1.0;
        double maxValue = 0;
        
        for (int i = 0; i < octaves; i++) {
            result += noise.noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;
            
            amplitude *= 0.5;   // Persistence
            frequency *= 2.0;   // Lacunarity
        }
        
        return result / maxValue;
    }
    
    public static double ridged(PerlinNoise noise, double x, double z, int octaves) {
        double result = 0;
        double amplitude = 1.0;
        double frequency = 1.0;
        
        for (int i = 0; i < octaves; i++) {
            double signal = noise.noise(x * frequency, z * frequency);
            signal = Math.abs(signal);
            signal = 1.0 - signal;
            signal = signal * signal;
            
            result += signal * amplitude;
            
            amplitude *= 0.5;
            frequency *= 2.0;
        }
        
        return result;
    }
    
    public static double turbulence(PerlinNoise noise, double x, double z, int octaves) {
        double result = 0;
        double amplitude = 1.0;
        double frequency = 1.0;
        
        for (int i = 0; i < octaves; i++) {
            result += Math.abs(noise.noise(x * frequency, z * frequency)) * amplitude;
            amplitude *= 0.5;
            frequency *= 2.0;
        }
        
        return result;
    }
}
```

---

## Performance Considerations

### Optimization Strategies

1. **Caching:** Cache noise values for repeated coordinates
2. **Integer Math:** Use integer coordinates when possible
3. **Lookup Tables:** Pre-compute gradients
4. **SIMD:** Consider vectorization for batch operations

### Benchmarking

```java
public class NoiseBenchmark {
    
    @Test
    public void benchmarkPerlin2D() {
        PerlinNoise noise = new PerlinNoise(12345);
        int iterations = 100_000;
        
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            double value = noise.noise(i * 0.1, i * 0.1);
        }
        long elapsed = System.nanoTime() - start;
        
        double nsPerCall = (double) elapsed / iterations;
        System.out.println("Perlin 2D: " + nsPerCall + " ns/call");
        // Target: < 100 ns/call
    }
}
```

### Performance Targets

| Function | Target | Acceptable | Unacceptable |
|----------|--------|------------|--------------|
| Perlin 2D | <100ns | <500ns | >1000ns |
| Perlin 3D | <200ns | <1000ns | >2000ns |
| Simplex 2D | <80ns | <400ns | >800ns |
| Voronoi | <500ns | <2000ns | >5000ns |
| FBM (4 oct) | <400ns | <2000ns | >4000ns |

---

## Testing

### Correctness Tests

```java
public class NoiseTest {
    
    @Test
    public void testPerlinRange() {
        PerlinNoise noise = new PerlinNoise(12345);
        
        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = noise.noise(x, z);
            
            assertTrue("Perlin out of range", value >= -1.0 && value <= 1.0);
        }
    }
    
    @Test
    public void testPerlinDeterminism() {
        PerlinNoise noise1 = new PerlinNoise(12345);
        PerlinNoise noise2 = new PerlinNoise(12345);
        
        for (int i = 0; i < 100; i++) {
            double x = i * 0.1;
            double z = i * 0.1;
            
            assertEquals(noise1.noise(x, z), noise2.noise(x, z), 0.0001);
        }
    }
    
    @Test
    public void testVoronoiCells() {
        VoronoiNoise voronoi = new VoronoiNoise(12345);
        
        // Points close together should have same cell ID
        int id1 = voronoi.getCellId(10.1, 5.1);
        int id2 = voronoi.getCellId(10.2, 5.1);
        
        assertEquals("Close points should share cell", id1, id2);
    }
}
```

### Visual Tests

Generate test images to verify noise quality:

```java
public class NoiseVisualizer {
    
    public static void generateImage(String filename, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        PerlinNoise noise = new PerlinNoise(12345);
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double value = noise.noise(x * 0.05, y * 0.05);
                int gray = (int) ((value + 1) * 127.5);
                img.setRGB(x, y, new Color(gray, gray, gray).getRGB());
            }
        }
        
        ImageIO.write(img, "PNG", new File(filename));
    }
}
```

---

## Next: Pattern Loader

See `06_PATTERN_LOADER.md` for file loading and script compilation.
