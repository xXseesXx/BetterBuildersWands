package portablejim.bbw.patterns.scripted;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for ScriptEngine. Tests compilation, execution, error handling, and return value handling.
 */
public class ScriptEngineTest {

    private ScriptEngine engine;

    @Before
    public void setUp() {
        engine = new ScriptEngine();
    }

    // ===== Compilation Tests =====

    @Test
    public void testSimpleCompilation() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 5\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        assertNotNull("Compiled script should not be null", compiled);
        assertEquals("Script name should match", "test.lua", compiled.getName());
    }

    @Test
    public void testCompilationWithMathLibrary() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return math.floor(math.sin(x) * 5)\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "math.lua");
        assertNotNull("Compilation with math should succeed", compiled);
    }

    @Test(expected = ScriptException.class)
    public void testMissingFunction() throws Exception {
        String script = "local x = 5";
        engine.compile(script, "invalid.lua");
    }

    @Test(expected = ScriptException.class)
    public void testReturnsNonFunction() throws Exception {
        String script = "return 42";
        engine.compile(script, "invalid.lua");
    }

    @Test(expected = ScriptException.class)
    public void testSyntaxError() throws Exception {
        String script = "function pattern() end end";
        engine.compile(script, "syntax_error.lua");
    }

    // ===== Execution Tests =====

    @Test
    public void testSimpleExecution() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 5\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("Should return 5", 5, result);
    }

    @Test
    public void testExecutionWithParameters() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return x + z\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 3, 0, 5, 0, 0, 0, null, 0);
        assertEquals("Should return x + z = 8", 8, result);
    }

    @Test
    public void testExecutionWithAllParameters() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return x + y + z + relX + relY + relZ + seed\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 1, 2, 3, 4, 5, 6, null, 100);
        assertEquals("Should return sum of all numeric params", 121, result);
    }

    @Test
    public void testExecutionWithRelativeCoordinates() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    return relX * 10 + relY\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 100, 200, 300, 3, 7, 0, null, 0);
        assertEquals("Should use relative coordinates", 37, result);
    }

    // ===== Return Value Tests =====

    @Test
    public void testNilReturn() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return nil\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("nil should map to -1 (gap)", -1, result);
    }

    @Test
    public void testZeroReturn() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 0\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("Should return 0", 0, result);
    }

    @Test
    public void testConditionalReturn() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if x % 2 == 0 then\n"
                + "        return 1\n"
                + "    else\n"
                + "        return nil\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result1 = engine.executePattern(compiled, 2, 0, 0, 0, 0, 0, null, 0);
        int result2 = engine.executePattern(compiled, 3, 0, 0, 0, 0, 0, null, 0);
        assertEquals("Even x should return 1", 1, result1);
        assertEquals("Odd x should return nil (-1)", -1, result2);
    }

    @Test(expected = ScriptException.class)
    public void testInvalidReturnString() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 'hello'\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
    }

    @Test(expected = ScriptException.class)
    public void testInvalidReturnTable() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return {}\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
    }

    // ===== Error Handling Tests =====

    @Test
    public void testCompilationErrorHasScriptName() {
        try {
            engine.compile("function bad() end end", "error.lua");
            fail("Should throw ScriptException");
        } catch (ScriptException e) {
            assertTrue("Error message should contain script name", e.getMessage().contains("error.lua"));
        }
    }

    @Test
    public void testRuntimeErrorHasScriptName() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    error('intentional error')\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "runtime_error.lua");
        try {
            engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
            fail("Should throw ScriptException");
        } catch (ScriptException e) {
            assertTrue("Error message should contain script name", e.getMessage().contains("runtime_error.lua"));
        }
    }

    @Test
    public void testDivisionByZeroHandled() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return 10 / 0\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        // Lua handles division by zero by returning inf, which converts to a large integer
        // This shouldn't crash, just return an unexpected value
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        // Just verify it doesn't throw
        assertTrue("Should handle division by zero", true);
    }

    // ===== Sandboxing Tests =====

    @Test
    public void testIoLibraryRemoved() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if io == nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("io library should be nil", 1, result);
    }

    @Test
    public void testOsLibraryRemoved() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if os == nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("os library should be nil", 1, result);
    }

    @Test
    public void testDebugLibraryRemoved() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if debug == nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("debug library should be nil", 1, result);
    }

    @Test
    public void testMathLibraryStillAvailable() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if math ~= nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("math library should be available", 1, result);
    }

    // ===== Reuse Tests =====

    @Test
    public void testScriptCanBeExecutedMultipleTimes() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" + "    return x\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");

        int result1 = engine.executePattern(compiled, 1, 0, 0, 0, 0, 0, null, 0);
        int result2 = engine.executePattern(compiled, 2, 0, 0, 0, 0, 0, null, 0);
        int result3 = engine.executePattern(compiled, 3, 0, 0, 0, 0, 0, null, 0);

        assertEquals("First execution should return 1", 1, result1);
        assertEquals("Second execution should return 2", 2, result2);
        assertEquals("Third execution should return 3", 3, result3);
    }

    @Test
    public void testEngineCanCompileMultipleScripts() throws Exception {
        String script1 = "function pattern() return 1 end; return pattern";
        String script2 = "function pattern() return 2 end; return pattern";

        CompiledScript compiled1 = engine.compile(script1, "test1.lua");
        CompiledScript compiled2 = engine.compile(script2, "test2.lua");

        int result1 = engine.executePattern(compiled1, 0, 0, 0, 0, 0, 0, null, 0);
        int result2 = engine.executePattern(compiled2, 0, 0, 0, 0, 0, 0, null, 0);

        assertEquals("First script should return 1", 1, result1);
        assertEquals("Second script should return 2", 2, result2);
    }

    // ===== API Binding Tests (TASK-08) =====

    @Test
    public void testUtilAPIAvailable() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if util ~= nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("util API should be available", 1, result);
    }

    @Test
    public void testNoiseAPIAvailable() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if noise ~= nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("noise API should be available", 1, result);
    }

    @Test
    public void testPaletteAPIAvailableViaParameter() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    if palette ~= nil then return 1 else return 0 end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 0, 0, 0, 0, 0, 0, null, 0);
        assertEquals("palette should be nil when not provided", 0, result);
    }

    @Test
    public void testUtilHashFunction() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local h = util.hash(x, z)\n"
                + "    return math.abs(h) % 10\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 5, 0, 7, 0, 0, 0, null, 0);
        assertTrue("Hash result should be 0-9", result >= 0 && result < 10);
    }

    @Test
    public void testNoisePerlinFunction() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local value = noise.perlin(x * 0.1, z * 0.1)\n"
                + "    if value >= -1 and value <= 1 then\n"
                + "        return 1\n"
                + "    else\n"
                + "        return 0\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 10, 0, 20, 0, 0, 0, null, 12345);
        assertEquals("Perlin noise should return value in [-1, 1]", 1, result);
    }

    @Test
    public void testNoiseFBMFunction() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local value = noise.fbm(x * 0.05, z * 0.05, 4)\n"
                + "    if value >= -1 and value <= 1 then\n"
                + "        return 1\n"
                + "    else\n"
                + "        return 0\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 10, 0, 20, 0, 0, 0, null, 12345);
        assertEquals("FBM noise should return value in [-1, 1]", 1, result);
    }

    @Test
    public void testNoiseVoronoiFunction() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local cellId = noise.voronoi(x * 0.1, z * 0.1)\n"
                + "    if cellId >= 0 then\n"
                + "        return 1\n"
                + "    else\n"
                + "        return 0\n"
                + "    end\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 10, 0, 20, 0, 0, 0, null, 12345);
        assertEquals("Voronoi should return positive cell ID", 1, result);
    }

    @Test
    public void testUtilMapFunction() throws Exception {
        String script = "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n"
                + "    local noise_val = noise.perlin(x * 0.1, z * 0.1)\n"
                + "    local mapped = util.map(noise_val, -1, 1, 0, 10)\n"
                + "    return math.floor(mapped)\n"
                + "end\n"
                + "return pattern";

        CompiledScript compiled = engine.compile(script, "test.lua");
        int result = engine.executePattern(compiled, 10, 0, 20, 0, 0, 0, null, 12345);
        assertTrue("Mapped value should be in [0, 10]", result >= 0 && result <= 10);
    }
}
