package portablejim.bbw.patterns.scripted;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.ThreeArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.jse.JsePlatform;

import portablejim.bbw.patterns.scripted.api.NoiseAPI;
import portablejim.bbw.patterns.scripted.api.PaletteAPI;
import portablejim.bbw.patterns.scripted.api.UtilAPI;

/**
 * Core script engine for compiling and executing Lua pattern scripts. Wraps LuaJ and provides a simplified API for the
 * pattern system.
 * 
 * Thread safety: Each ScriptEngine instance should be used by only one thread at a time. Use ScriptEnginePool for
 * concurrent access.
 */
public class ScriptEngine {

    private final Globals globals;
    private final long createdAt;

    /**
     * Create a new script engine with a sandboxed Lua environment.
     * <p>
     * Initializes the Lua environment with:
     * <ul>
     * <li>Standard Lua libraries (math, string, table)</li>
     * <li>Security sandbox (removes io, os, debug, etc.)</li>
     * <li>Custom utility API (util) - bound but not seeded</li>
     * </ul>
     * <p>
     * Note: NoiseAPI and PaletteAPI are bound per-execution with appropriate seeds in the executePattern method to
     * ensure deterministic behavior.
     */
    public ScriptEngine() {
        // Create Lua globals with standard libraries
        this.globals = JsePlatform.standardGlobals();
        this.createdAt = System.currentTimeMillis();

        // Apply comprehensive sandbox security (TASK-07)
        ScriptSandbox sandbox = new ScriptSandbox();
        sandbox.apply(globals);

        // Bind UtilAPI manually (CoerceJavaToLua doesn't work well with primitive params)
        final UtilAPI utilAPI = new UtilAPI();
        LuaValue util = new LuaTable();
        util.set("hash", new TwoArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2) {
                return LuaValue.valueOf(utilAPI.hash(arg1.todouble(), arg2.todouble()));
            }
        });
        util.set("hash3d", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(utilAPI.hash3d(arg1.todouble(), arg2.todouble(), arg3.todouble()));
            }
        });
        util.set("distance", new VarArgFunction() {

            @Override
            public Varargs invoke(Varargs args) {
                return LuaValue.valueOf(
                        utilAPI.distance(
                                args.arg(1).todouble(),
                                args.arg(2).todouble(),
                                args.arg(3).todouble(),
                                args.arg(4).todouble()));
            }
        });
        util.set("manhattan", new VarArgFunction() {

            @Override
            public Varargs invoke(Varargs args) {
                return LuaValue.valueOf(
                        utilAPI.manhattan(
                                args.arg(1).todouble(),
                                args.arg(2).todouble(),
                                args.arg(3).todouble(),
                                args.arg(4).todouble()));
            }
        });
        util.set("map", new VarArgFunction() {

            @Override
            public Varargs invoke(Varargs args) {
                return LuaValue.valueOf(
                        utilAPI.map(
                                args.arg(1).todouble(),
                                args.arg(2).todouble(),
                                args.arg(3).todouble(),
                                args.arg(4).todouble(),
                                args.arg(5).todouble()));
            }
        });
        util.set("clamp", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(utilAPI.clamp(arg1.todouble(), arg2.todouble(), arg3.todouble()));
            }
        });
        globals.set("util", util);
    }

    /**
     * Compile Lua source code to executable script. The script must return a function that will be used as the pattern
     * function.
     * 
     * Expected format:
     * 
     * <pre>
     * function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
     *     -- pattern logic
     *     return 0  -- or nil for gap
     * end
     * return pattern
     * </pre>
     * 
     * @param source Lua source code
     * @param name   Script name (for error reporting)
     * @return Compiled script
     * @throws ScriptException if compilation fails or script format is invalid
     */
    public CompiledScript compile(String source, String name) throws ScriptException {
        try {
            // Check script size before compilation (TASK-07)
            MemoryGuard.checkScriptSize(source, name);

            // Load and compile the source code
            LuaValue chunk = globals.load(source, name);

            // Execute the script to get the pattern function
            LuaValue result = chunk.call();

            // Validate it's a function
            if (!result.isfunction()) {
                throw new ScriptException(
                        name,
                        "Script must return a function (e.g., 'return pattern'). " + "Got: " + result.typename());
            }

            return new CompiledScript(result.checkfunction(), name);

        } catch (LuaError e) {
            throw new ScriptException(name, "Compilation failed", e);
        }
    }

    /**
     * Execute a compiled pattern function.
     * <p>
     * This method:
     * <ol>
     * <li>Binds NoiseAPI and PaletteAPI to Lua globals with pattern seed</li>
     * <li>Installs instruction counter for timeout enforcement</li>
     * <li>Invokes the pattern function with coordinates</li>
     * <li>Returns the palette index or -1 for gap</li>
     * </ol>
     * 
     * @param script  Compiled script to execute
     * @param x       World X coordinate
     * @param y       World Y coordinate
     * @param z       World Z coordinate
     * @param relX    Relative X coordinate within pattern
     * @param relY    Relative Y coordinate within pattern
     * @param relZ    Relative Z coordinate within pattern
     * @param palette Palette API instance with block entries
     * @param seed    Pattern seed (used for noise and random functions)
     * @return Palette index (0-based), or -1 for gap (nil return)
     * @throws ScriptException if execution fails or return type is invalid
     */
    public int executePattern(CompiledScript script, int x, int y, int z, int relX, int relY, int relZ,
            PaletteAPI palette, long seed) throws ScriptException {

        // Bind NoiseAPI with seed (TASK-08)
        final NoiseAPI noiseAPI = new NoiseAPI(seed);
        LuaValue noise = new LuaTable();
        noise.set("perlin", new TwoArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2) {
                return LuaValue.valueOf(noiseAPI.perlin(arg1.todouble(), arg2.todouble()));
            }
        });
        noise.set("perlin3d", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(noiseAPI.perlin3d(arg1.todouble(), arg2.todouble(), arg3.todouble()));
            }
        });
        noise.set("simplex", new TwoArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2) {
                return LuaValue.valueOf(noiseAPI.simplex(arg1.todouble(), arg2.todouble()));
            }
        });
        noise.set("simplex3d", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(noiseAPI.simplex3d(arg1.todouble(), arg2.todouble(), arg3.todouble()));
            }
        });
        noise.set("fbm", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(noiseAPI.fbm(arg1.todouble(), arg2.todouble(), arg3.toint()));
            }
        });
        noise.set("ridged", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(noiseAPI.ridged(arg1.todouble(), arg2.todouble(), arg3.toint()));
            }
        });
        noise.set("turbulence", new ThreeArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2, LuaValue arg3) {
                return LuaValue.valueOf(noiseAPI.turbulence(arg1.todouble(), arg2.todouble(), arg3.toint()));
            }
        });
        noise.set("voronoi", new TwoArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2) {
                return LuaValue.valueOf(noiseAPI.voronoi(arg1.todouble(), arg2.todouble()));
            }
        });
        noise.set("worley", new TwoArgFunction() {

            @Override
            public LuaValue call(LuaValue arg1, LuaValue arg2) {
                return LuaValue.valueOf(noiseAPI.worley(arg1.todouble(), arg2.todouble()));
            }
        });
        globals.set("noise", noise);

        // Bind PaletteAPI
        if (palette != null) {
            final PaletteAPI paletteAPI = palette;
            LuaValue paletteTable = new LuaTable();
            paletteTable.set("size", new ZeroArgFunction() {

                @Override
                public LuaValue call() {
                    return LuaValue.valueOf(paletteAPI.size());
                }
            });
            paletteTable.set("getWeight", new OneArgFunction() {

                @Override
                public LuaValue call(LuaValue arg) {
                    return LuaValue.valueOf(paletteAPI.getWeight(arg.toint()));
                }
            });
            paletteTable.set("pickWeighted", new ZeroArgFunction() {

                @Override
                public LuaValue call() {
                    return LuaValue.valueOf(paletteAPI.pickWeighted());
                }
            });
            globals.set("palette", paletteTable);
        } else {
            globals.set("palette", LuaValue.NIL);
        }

        // Begin execution tracking for timeout enforcement (TASK-07)
        InstructionCounter.beginExecution();

        try {
            // Install debug hook for this execution
            InstructionCounter counter = new InstructionCounter();
            LuaValue debug = globals.get("debug");
            if (!debug.isnil() && debug.istable()) {
                LuaValue sethook = debug.get("sethook");
                if (!sethook.isnil()) {
                    // Call debug.sethook(counter, "", 1000)
                    sethook.invoke(
                            new LuaValue[] { counter, LuaValue.valueOf(""), // empty mask = count events only
                                    LuaValue.valueOf(1000) // check every 1000 instructions
                            });
                }
            }

            // Prepare arguments
            // Note: palette, noise, and seed are available as globals, but we pass them
            // as parameters too for compatibility with the pattern function signature
            LuaValue[] args = new LuaValue[] { LuaValue.valueOf(x), LuaValue.valueOf(y), LuaValue.valueOf(z),
                    LuaValue.valueOf(relX), LuaValue.valueOf(relY), LuaValue.valueOf(relZ), globals.get("palette"), // Use
                                                                                                                    // global
                                                                                                                    // reference
                    globals.get("noise"), // Use global reference
                    LuaValue.valueOf(seed) };

            // Execute the pattern function
            LuaValue result = script.getFunction().invoke(args).arg1();

            // Handle return value
            if (result.isnil()) {
                return -1; // Gap (no block placed)
            } else if (result.isnumber()) {
                return result.toint();
            } else {
                throw new ScriptException(
                        script.getName(),
                        "Invalid return type: " + result.typename() + " (expected number or nil)");
            }

        } catch (LuaError e) {
            // Check if timeout occurred
            if (InstructionCounter.hasTimedOut()) {
                throw new ScriptException(
                        script.getName(),
                        "Execution timeout - simplify your calculations or reduce loop iterations",
                        e);
            }
            throw new ScriptException(script.getName(), "Runtime error", e);

        } finally {
            // Always end execution tracking
            InstructionCounter.endExecution();

            // Clear the debug hook
            LuaValue debug = globals.get("debug");
            if (!debug.isnil() && debug.istable()) {
                LuaValue sethook = debug.get("sethook");
                if (!sethook.isnil()) {
                    sethook.call(); // Clear hook
                }
            }
        }
    }

    /**
     * Get the Lua globals for this engine. Used for advanced operations like registering custom APIs.
     * 
     * @return Lua globals
     */
    public Globals getGlobals() {
        return globals;
    }

    /**
     * Get the creation timestamp of this engine.
     * 
     * @return Timestamp when this engine was created (milliseconds since epoch)
     */
    public long getCreatedAt() {
        return createdAt;
    }
}
