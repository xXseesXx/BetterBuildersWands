package portablejim.bbw.patterns.scripted;

import org.luaj.vm2.LuaFunction;

/**
 * Container for a compiled Lua script. Holds the compiled pattern function and metadata about compilation.
 */
public class CompiledScript {

    private final LuaFunction function;
    private final String name;
    private final long compiledAt;

    /**
     * Create a compiled script.
     * 
     * @param function The compiled Lua function
     * @param name     Name of the script (for error reporting)
     */
    public CompiledScript(LuaFunction function, String name) {
        this.function = function;
        this.name = name;
        this.compiledAt = System.currentTimeMillis();
    }

    /**
     * Get the compiled Lua function.
     * 
     * @return The LuaFunction that was compiled
     */
    public LuaFunction getFunction() {
        return function;
    }

    /**
     * Get the script name.
     * 
     * @return Script name
     */
    public String getName() {
        return name;
    }

    /**
     * Get the compilation timestamp.
     * 
     * @return Timestamp when this script was compiled (milliseconds since epoch)
     */
    public long getCompiledAt() {
        return compiledAt;
    }
}
