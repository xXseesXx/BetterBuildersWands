package portablejim.bbw;

import static org.junit.Assert.*;

import org.junit.Test;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.JsePlatform;

/**
 * Test to verify LuaJ dependency is available and working correctly. This is a basic smoke test for the scripted
 * pattern system foundation.
 */
public class LuaJTest {

    @Test
    public void testLuaJAvailable() {
        // Verify we can create a Lua globals instance
        Globals globals = JsePlatform.standardGlobals();
        assertNotNull("LuaJ Globals should be available", globals);
    }

    @Test
    public void testBasicLuaExecution() {
        // Verify we can execute basic Lua code
        Globals globals = JsePlatform.standardGlobals();
        LuaValue result = globals.load("return 2 + 2").call();
        assertEquals("Basic Lua math should work", 4, result.toint());
    }

    @Test
    public void testLuaFunctions() {
        // Verify we can define and call Lua functions
        Globals globals = JsePlatform.standardGlobals();
        globals.load("function add(a, b) return a + b end").call();
        LuaValue add = globals.get("add");
        assertNotNull("Lua function should be defined", add);

        LuaValue result = add.call(LuaValue.valueOf(10), LuaValue.valueOf(5));
        assertEquals("Lua function should execute correctly", 15, result.toint());
    }

    @Test
    public void testLuaMathLibrary() {
        // Verify math library is available (needed for patterns)
        Globals globals = JsePlatform.standardGlobals();
        LuaValue result = globals.load("return math.sin(0)").call();
        assertEquals("Math library should be available", 0.0, result.todouble(), 0.001);
    }
}
