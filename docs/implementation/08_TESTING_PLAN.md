# Comprehensive Testing Plan

## Testing Strategy

### Test Pyramid

```
           ╱╲
          ╱  ╲
         ╱ E2E╲        5%  - End-to-end (in-game)
        ╱──────╲
       ╱        ╲
      ╱Integration╲     15% - Integration tests
     ╱────────────╲
    ╱              ╲
   ╱  Unit Tests    ╲   80% - Unit tests
  ╱──────────────────╲
```

---

## 1. Unit Tests

### 1.1 Script Engine Tests

**File:** `test/java/portablejim/bbw/patterns/scripted/ScriptEngineTest.java`

```java
public class ScriptEngineTest {
    
    @Test
    public void testSimpleScript() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script = 
            "function pattern() return 5 end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
        
        assertEquals(5, result);
    }
    
    @Test
    public void testMathOperations() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script =
            "function pattern(x, y, z)\n" +
            "    return math.floor(math.sin(x) * 10)\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 3,0,0, 0,0,0, null, 0);
        
        assertTrue(result >= -10 && result <= 10);
    }
    
    @Test
    public void testNilReturn() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script =
            "function pattern() return nil end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
        
        assertEquals(-1, result); // Gap
    }
    
    @Test(expected = ScriptException.class)
    public void testInvalidReturn() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script =
            "function pattern() return 'hello' end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test
    public void testParameterPassing() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script =
            "function pattern(x, y, z, relX, relY, relZ)\n" +
            "    return relX + relZ\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 100,50,200, 3,0,5, null, 0);
        
        assertEquals(8, result); // 3 + 5
    }
}
```

### 1.2 Sandbox Security Tests

```java
public class SandboxSecurityTest {
    
    @Test(expected = LuaError.class)
    public void testFileIOBlocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious =
            "function pattern()\n" +
            "    local f = io.open('/etc/passwd', 'r')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(malicious, "test.lua");
        engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = ScriptException.class)
    public void testInfiniteLoopTimeout() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious =
            "function pattern()\n" +
            "    while true do end\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(malicious, "test.lua");
        engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = LuaError.class)
    public void testOSAccessBlocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious =
            "function pattern()\n" +
            "    os.execute('echo hello')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(malicious, "test.lua");
        engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = LuaError.class)
    public void testRequireBlocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious =
            "function pattern()\n" +
            "    require('socket')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(malicious, "test.lua");
        engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test
    public void testIterationLimit() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String script =
            "function pattern()\n" +
            "    for i = 1, 1000000 do\n" +
            "        -- This should timeout\n" +
            "    end\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript compiled = engine.compile(script, "test.lua");
        
        try {
            engine.executePattern(compiled, 0,0,0, 0,0,0, null, 0);
            fail("Should have timed out");
        } catch (ScriptException e) {
            assertTrue(e.getMessage().contains("timeout"));
        }
    }
}
```

### 1.3 Noise Function Tests

```java
public class NoiseTest {
    
    @Test
    public void testPerlinRange() {
        PerlinNoise noise = new PerlinNoise(12345);
        
        for (int i = 0; i < 10000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = noise.noise(x, z);
            
            assertTrue("Perlin out of range: " + value, 
                value >= -1.0 && value <= 1.0);
        }
    }
    
    @Test
    public void testPerlinDeterminism() {
        PerlinNoise noise1 = new PerlinNoise(12345);
        PerlinNoise noise2 = new PerlinNoise(12345);
        
        for (int i = 0; i < 1000; i++) {
            double x = i * 0.1;
            double z = i * 0.1;
            
            assertEquals(noise1.noise(x, z), noise2.noise(x, z), 0.0001);
        }
    }
    
    @Test
    public void testPerlinDifferentSeeds() {
        PerlinNoise noise1 = new PerlinNoise(12345);
        PerlinNoise noise2 = new PerlinNoise(54321);
        
        double v1 = noise1.noise(10, 20);
        double v2 = noise2.noise(10, 20);
        
        assertNotEquals("Different seeds should produce different values", v1, v2, 0.001);
    }
    
    @Test
    public void testSimplex() {
        SimplexNoise noise = new SimplexNoise(12345);
        
        for (int i = 0; i < 1000; i++) {
            double x = Math.random() * 100;
            double z = Math.random() * 100;
            double value = noise.noise(x, z);
            
            assertTrue("Simplex out of range: " + value,
                value >= -1.0 && value <= 1.0);
        }
    }
    
    @Test
    public void testVoronoiConsistency() {
        VoronoiNoise voronoi = new VoronoiNoise(12345);
        
        // Points close together should have same cell
        int id1 = voronoi.getCellId(10.1, 5.1);
        int id2 = voronoi.getCellId(10.15, 5.1);
        
        assertEquals("Close points should share cell", id1, id2);
    }
}
```

### 1.4 Pattern Loader Tests

```java
public class PatternLoaderTest {
    
    @Test
    public void testLoadPattern() throws Exception {
        File tempDir = createTempDir();
        File patternFile = new File(tempDir, "test.lua");
        
        writeFile(patternFile,
            "function pattern() return 0 end\n" +
            "return pattern");
        
        PatternScriptLoader loader = new PatternScriptLoader(tempDir);
        ScriptedPattern pattern = loader.loadPattern("test");
        
        assertNotNull(pattern);
        assertEquals("test", pattern.getName());
    }
    
    @Test
    public void testCacheInvalidation() throws Exception {
        File tempDir = createTempDir();
        File patternFile = new File(tempDir, "test.lua");
        
        writeFile(patternFile, "function pattern() return 0 end\nreturn pattern");
        
        PatternScriptLoader loader = new PatternScriptLoader(tempDir);
        ScriptedPattern p1 = loader.loadPattern("test");
        
        // Modify file
        Thread.sleep(100); // Ensure different mod time
        writeFile(patternFile, "function pattern() return 1 end\nreturn pattern");
        
        ScriptedPattern p2 = loader.loadPattern("test");
        
        // Should be recompiled
        assertNotSame(p1.getCompiledScript(), p2.getCompiledScript());
    }
    
    @Test
    public void testDiscoverRecursive() throws Exception {
        File tempDir = createTempDir();
        File subdir = new File(tempDir, "custom");
        subdir.mkdirs();
        
        writeFile(new File(tempDir, "pattern1.lua"), "");
        writeFile(new File(subdir, "pattern2.lua"), "");
        
        PatternScriptLoader loader = new PatternScriptLoader(tempDir);
        List<File> patterns = loader.discoverPatterns();
        
        assertEquals(2, patterns.size());
    }
}
```

---

## 2. Integration Tests

### 2.1 Full Pattern Execution

```java
public class PatternIntegrationTest {
    
    @Test
    public void testCheckerboardPattern() throws Exception {
        ScriptedPattern pattern = loadPattern("checkerboard.lua");
        
        PaletteEntry stone = new PaletteEntry(Blocks.stone, 0, 64);
        PaletteEntry cobble = new PaletteEntry(Blocks.cobblestone, 0, 64);
        List<PaletteEntry> palette = Arrays.asList(stone, cobble);
        
        // Test 3x3 grid
        int[][] expected = {
            {0, 1, 0},
            {1, 0, 1},
            {0, 1, 0}
        };
        
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                int result = pattern.sample(x, 0, z, x, 0, z, palette, 0);
                assertEquals("Mismatch at (" + x + "," + z + ")",
                    expected[x][z], result);
            }
        }
    }
    
    @Test
    public void testNoisePattern() throws Exception {
        ScriptedPattern pattern = loadPattern("natural_stone.lua");
        
        List<PaletteEntry> palette = createStonePalette();
        
        // Test that it produces valid results
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                int result = pattern.sample(x, 0, z, x, 0, z, palette, 12345);
                
                assertTrue("Invalid palette index: " + result,
                    result >= 0 && result < palette.size());
            }
        }
    }
    
    @Test
    public void testLargePattern() throws Exception {
        ScriptedPattern pattern = loadPattern("checkerboard.lua");
        List<PaletteEntry> palette = createTestPalette();
        
        long start = System.nanoTime();
        
        // Execute 1000 blocks
        for (int i = 0; i < 1000; i++) {
            pattern.sample(i, 0, 0, i, 0, 0, palette, 0);
        }
        
        long elapsed = System.nanoTime() - start;
        double msPerBlock = (elapsed / 1_000_000.0) / 1000.0;
        
        System.out.println("Performance: " + msPerBlock + " ms/block");
        assertTrue("Too slow: " + msPerBlock + " ms/block",
            msPerBlock < 1.0); // Target: < 1ms per block
    }
}
```

### 2.2 Performance Benchmarks

```java
public class PerformanceBenchmark {
    
    @Test
    public void benchmarkSimplePattern() {
        measure("Simple (checkerboard)", () -> {
            ScriptedPattern pattern = loadPattern("checkerboard.lua");
            return () -> pattern.sample(5, 0, 5, 5, 0, 5, createTestPalette(), 0);
        });
    }
    
    @Test
    public void benchmarkNoisePattern() {
        measure("Noise (perlin)", () -> {
            ScriptedPattern pattern = loadPattern("natural_stone.lua");
            return () -> pattern.sample(5, 0, 5, 5, 0, 5, createTestPalette(), 0);
        });
    }
    
    @Test
    public void benchmarkComplexPattern() {
        measure("Complex (FBM 4 octaves)", () -> {
            ScriptedPattern pattern = loadPattern("terrain_fbm.lua");
            return () -> pattern.sample(5, 0, 5, 5, 0, 5, createTestPalette(), 0);
        });
    }
    
    private void measure(String name, Supplier<Runnable> patternSupplier) {
        Runnable pattern = patternSupplier.get();
        
        // Warmup
        for (int i = 0; i < 1000; i++) {
            pattern.run();
        }
        
        // Measure
        long start = System.nanoTime();
        for (int i = 0; i < 10000; i++) {
            pattern.run();
        }
        long elapsed = System.nanoTime() - start;
        
        double nsPerCall = (double) elapsed / 10000.0;
        System.out.println(String.format("%s: %.2f ns/call (%.3f ms/1000 blocks)",
            name, nsPerCall, nsPerCall / 1_000_000.0 * 1000));
    }
}
```

---

## 3. End-to-End Tests

### 3.1 Manual Test Cases

**Test Case 1: Basic Pattern Placement**
1. Load Minecraft with mod
2. Give player wand: `/give @p betterbuilderswands:wandStone`
3. Fill wand palette with two block types
4. Select checkerboard pattern: `/bbw pattern checkerboard`
5. Right-click on ground
6. **Expected:** Checkerboard pattern appears

**Test Case 2: Pattern Error Handling**
1. Create invalid pattern file with syntax error
2. Reload patterns: `/bbw reload`
3. Try to select broken pattern
4. **Expected:** Error message in chat with line number and hint

**Test Case 3: Large Pattern Performance**
1. Create 64x64x64 area pattern
2. Use noise-based pattern
3. Execute with wand
4. **Expected:** Completes in < 5 seconds, no lag

**Test Case 4: Pattern Hot Reload**
1. Load pattern
2. Edit pattern file while game running
3. Reload: `/bbw reload`
4. Execute pattern
5. **Expected:** New pattern logic applies

### 3.2 Automated E2E Tests (Minecraft Test Framework)

```java
@GameTest(template = "empty_3x3")
public class PatternGameTest {
    
    @GameTestTemplate
    public void testWandPlacement(GameTestHelper helper) {
        // Setup
        Player player = helper.makeMockPlayer();
        ItemStack wand = new ItemStack(ModItems.WAND_STONE);
        
        // Add blocks to palette
        WandNBT.addToPalette(wand, new ItemStack(Blocks.STONE));
        WandNBT.addToPalette(wand, new ItemStack(Blocks.COBBLESTONE));
        WandNBT.setPattern(wand, "checkerboard");
        
        // Execute
        BlockPos start = new BlockPos(0, 1, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        wand.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(start), Direction.UP, start, false)));
        
        // Verify
        helper.assertBlockPresent(Blocks.STONE, 0, 1, 0);
        helper.assertBlockPresent(Blocks.COBBLESTONE, 1, 1, 0);
        helper.assertBlockPresent(Blocks.STONE, 0, 1, 1);
        
        helper.succeed();
    }
}
```

---

## 4. Regression Tests

### Critical Bugs to Test

```java
public class RegressionTest {
    
    @Test
    public void testBug_DivisionByZeroInPattern() {
        // Bug: Patterns could crash on division by zero
        // Fix: Proper error handling
        
        String script =
            "function pattern(x) return 10 / x end\n" +
            "return pattern";
        
        // Should not crash, should return error
        // ...
    }
    
    @Test
    public void testBug_CacheNotInvalidatingOnFileChange() {
        // Bug: Cached patterns weren't reloading when file changed
        // Fix: Check file mod time
        
        // ...
    }
    
    @Test
    public void testBug_MemoryLeakInScriptEngine() {
        // Bug: Script engines not properly cleaned up
        // Fix: Engine pooling with proper release
        
        // ...
    }
}
```

---

## 5. Test Coverage Goals

### Coverage Targets

| Component | Target | Minimum |
|-----------|--------|---------|
| ScriptEngine | 90% | 80% |
| ScriptSandbox | 95% | 85% |
| NoiseAPI | 85% | 75% |
| PatternLoader | 85% | 75% |
| ErrorHandler | 80% | 70% |
| **Overall** | **85%** | **75%** |

### Measuring Coverage

```bash
# Using JaCoCo
./gradlew test jacocoTestReport

# View report
open build/reports/jacoco/test/html/index.html
```

---

## 6. Continuous Integration

### CI Pipeline

```yaml
# .github/workflows/test.yml
name: Test

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      
      - name: Set up JDK 8
        uses: actions/setup-java@v2
        with:
          java-version: '8'
      
      - name: Run tests
        run: ./gradlew test
      
      - name: Generate coverage report
        run: ./gradlew jacocoTestReport
      
      - name: Upload coverage
        uses: codecov/codecov-action@v2
        with:
          files: ./build/reports/jacoco/test/jacocoTestReport.xml
      
      - name: Security scan
        run: ./gradlew dependencyCheckAnalyze
```

---

## 7. Test Maintenance

### When to Update Tests

- [ ] When adding new features
- [ ] When fixing bugs (add regression test)
- [ ] When refactoring (ensure tests still pass)
- [ ] When API changes (update integration tests)
- [ ] Before each release (run full suite)

### Test Review Checklist

- [ ] All tests pass locally
- [ ] Code coverage meets targets
- [ ] Security tests pass
- [ ] Performance benchmarks acceptable
- [ ] E2E tests verified
- [ ] Documentation updated

---

## Summary

This testing plan provides:
- **80% unit tests** for fast feedback
- **15% integration tests** for component interaction
- **5% E2E tests** for real-world validation
- **Security testing** for sandbox verification
- **Performance benchmarks** for optimization
- **CI integration** for automated verification

Total estimated test suite execution time: < 5 minutes
