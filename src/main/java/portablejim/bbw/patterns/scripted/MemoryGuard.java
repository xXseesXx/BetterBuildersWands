package portablejim.bbw.patterns.scripted;

/**
 * Provides memory limiting utilities for script execution.
 * 
 * LuaJ doesn't provide direct memory limiting, but we can: 1. Limit script source code size 2. Detect and prevent
 * excessive memory usage patterns
 * 
 * These limits prevent denial-of-service attacks via memory exhaustion.
 */
public class MemoryGuard {

    // Maximum script source code size in characters
    private static final long MAX_SCRIPT_SIZE = 100_000; // 100KB source code

    // Maximum table size (number of entries)
    private static final int MAX_TABLE_SIZE = 10_000; // entries

    /**
     * Check if script source is within size limit. Should be called before compiling a script.
     * 
     * @param source Lua source code
     * @throws ScriptException if script exceeds size limit
     */
    public static void checkScriptSize(String source) throws ScriptException {
        if (source == null) {
            throw new ScriptException("unknown", "Script source is null");
        }

        if (source.length() > MAX_SCRIPT_SIZE) {
            throw new ScriptException(
                    "unknown",
                    "Script too large: " + source.length()
                            + " characters (max "
                            + MAX_SCRIPT_SIZE
                            + "). "
                            + "Break your pattern into smaller functions or simplify the logic.");
        }
    }

    /**
     * Check if script source is within size limit.
     * 
     * @param source     Lua source code
     * @param scriptName Script name for error reporting
     * @throws ScriptException if script exceeds size limit
     */
    public static void checkScriptSize(String source, String scriptName) throws ScriptException {
        if (source == null) {
            throw new ScriptException(scriptName, "Script source is null");
        }

        if (source.length() > MAX_SCRIPT_SIZE) {
            throw new ScriptException(
                    scriptName,
                    "Script too large: " + source.length()
                            + " characters (max "
                            + MAX_SCRIPT_SIZE
                            + "). "
                            + "Break your pattern into smaller functions or simplify the logic.");
        }
    }

    /**
     * Get the maximum allowed script size in characters.
     * 
     * @return maximum script size
     */
    public static long getMaxScriptSize() {
        return MAX_SCRIPT_SIZE;
    }

    /**
     * Get the maximum allowed table size in entries.
     * 
     * @return maximum table size
     */
    public static int getMaxTableSize() {
        return MAX_TABLE_SIZE;
    }
}
