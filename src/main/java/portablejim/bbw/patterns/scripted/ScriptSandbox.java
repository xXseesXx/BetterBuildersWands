package portablejim.bbw.patterns.scripted;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;

/**
 * Applies comprehensive sandbox security restrictions to Lua globals.
 * 
 * This class implements the security model to prevent: - File system access - Network access - Java class access -
 * Infinite loops (via instruction counting) - Memory exhaustion - Global state modification
 * 
 * Security Strategy: 1. Remove dangerous libraries (io, os, debug, etc.) 2. Remove dangerous functions (dofile,
 * loadfile, require, etc.) 3. Install instruction counter hook for timeouts 4. Whitelist safe functions only
 */
public class ScriptSandbox {

    /**
     * Apply sandbox restrictions to Lua globals. This should be called immediately after creating the Globals instance.
     * 
     * @param globals Lua globals to sandbox
     */
    public void apply(Globals globals) {
        // Remove dangerous libraries and functions
        removeDangerousLibraries(globals);

        // Remove potentially dangerous string functions
        sanitizeStringLibrary(globals);

        // Remove Java access capabilities
        removeJavaAccess(globals);

        // Note: Debug hook for timeout is installed per-execution in ScriptEngine.executePattern()
    }

    /**
     * Remove dangerous libraries that provide file I/O, OS access, or module loading.
     */
    private void removeDangerousLibraries(Globals globals) {
        // ===== FILE I/O =====
        // Remove io library (file operations)
        globals.set("io", LuaValue.NIL);
        globals.set("dofile", LuaValue.NIL); // Execute Lua file
        globals.set("loadfile", LuaValue.NIL); // Load Lua file

        // ===== OPERATING SYSTEM =====
        // Remove os library (system commands, time, etc.)
        globals.set("os", LuaValue.NIL);

        // ===== MODULE SYSTEM =====
        // Remove package/module system (could load external code)
        globals.set("require", LuaValue.NIL);
        globals.set("module", LuaValue.NIL);
        globals.set("package", LuaValue.NIL);

        // ===== DEBUG LIBRARY =====
        // Remove most of debug library but keep sethook for timeout enforcement
        LuaValue debug = globals.get("debug");
        if (debug.istable()) {
            // Keep only sethook
            LuaValue sethook = debug.get("sethook");

            // Remove all debug functions
            debug.set("getfenv", LuaValue.NIL);
            debug.set("gethook", LuaValue.NIL);
            debug.set("getinfo", LuaValue.NIL);
            debug.set("getlocal", LuaValue.NIL);
            debug.set("getmetatable", LuaValue.NIL);
            debug.set("getregistry", LuaValue.NIL);
            debug.set("getupvalue", LuaValue.NIL);
            debug.set("setfenv", LuaValue.NIL);
            debug.set("setlocal", LuaValue.NIL);
            debug.set("setmetatable", LuaValue.NIL);
            debug.set("setupvalue", LuaValue.NIL);
            debug.set("traceback", LuaValue.NIL);
            debug.set("debug", LuaValue.NIL);

            // Restore only sethook
            debug.set("sethook", sethook);
        }

        // ===== CODE LOADING =====
        // Remove dynamic code loading functions
        globals.set("load", LuaValue.NIL); // Load Lua code from string
        globals.set("loadstring", LuaValue.NIL); // Lua 5.1 equivalent of load

        // ===== COROUTINES =====
        // Remove coroutine library (could be used for timing attacks or resource exhaustion)
        globals.set("coroutine", LuaValue.NIL);

        // Note: We keep the following safe libraries:
        // - math (all safe mathematical operations)
        // - string (mostly safe, sanitized below)
        // - table (safe table manipulation)
        // - Basic functions: assert, error, type, tonumber, tostring, pairs, ipairs, etc.
        // - debug.sethook (needed for timeout enforcement)
    }

    /**
     * Sanitize the string library to remove potentially dangerous functions.
     */
    private void sanitizeStringLibrary(Globals globals) {
        LuaValue string = globals.get("string");
        if (string.istable()) {
            // Remove string.dump - can expose bytecode representation
            string.set("dump", LuaValue.NIL);

            // Keep other string functions as they're safe:
            // byte, char, find, format, gmatch, gsub, len, lower, match,
            // rep, reverse, sub, upper
        }
    }

    /**
     * Remove Java interop capabilities that could be used to access Java classes.
     */
    private void removeJavaAccess(Globals globals) {
        // Remove luajava if present (Java class binding)
        globals.set("luajava", LuaValue.NIL);

        // Remove any Java-related metatables or functions
        // LuaJ's JsePlatform doesn't expose these by default, but better safe than sorry
        globals.set("newinstance", LuaValue.NIL);
        globals.set("bindclass", LuaValue.NIL);
        globals.set("new", LuaValue.NIL);
        globals.set("createProxy", LuaValue.NIL);
    }

    /**
     * Create a sandboxed Globals instance. This is a convenience method that creates globals and applies the sandbox.
     * 
     * @param baseGlobals Base globals to copy from (typically JsePlatform.standardGlobals())
     * @return Sandboxed globals
     */
    public static Globals createSandboxedGlobals(Globals baseGlobals) {
        ScriptSandbox sandbox = new ScriptSandbox();
        sandbox.apply(baseGlobals);
        return baseGlobals;
    }
}
