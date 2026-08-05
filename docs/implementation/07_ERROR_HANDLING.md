# Error Handling & User Experience

## Error Categories

### 1. Compilation Errors
- Syntax errors in Lua code
- Missing return statement
- Invalid function signature

### 2. Runtime Errors
- Execution timeout
- Invalid return value
- Lua runtime exceptions
- Division by zero, etc.

### 3. System Errors
- File not found
- Permission denied
- Out of memory
- Script too large

---

## Error Message Design

### Principles

1. **Be specific:** Tell user exactly what went wrong
2. **Be helpful:** Suggest how to fix it
3. **Be clear:** No jargon or technical details unless necessary
4. **Be actionable:** User should know what to do next

### Message Template

```
[Better Builder's Wands] Error in pattern '{pattern_name}':
  Line {line_number}: {error_description}
  Hint: {helpful_suggestion}
```

---

## Common Errors & Messages

### Syntax Error

**Error:**
```lua
function pattern(x, y, z)
    return 0
-- Missing 'end'
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Line 2: Unexpected end of file
  Hint: Check that all 'function', 'if', and 'for' blocks have matching 'end'
```

### Invalid Return Type

**Error:**
```lua
function pattern()
    return "hello"  -- Should be number or nil
end
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Line 2: Invalid return type (expected number or nil, got string)
  Hint: Return a palette index (0-26) or nil for gaps
```

### Execution Timeout

**Error:**
```lua
function pattern()
    while true do end  -- Infinite loop
end
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Line 2: Execution timeout (5ms exceeded)
  Hint: Simplify your calculations or reduce noise octaves
```

### Forbidden Function

**Error:**
```lua
function pattern()
    io.open("/etc/passwd")  -- Not allowed
end
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Line 2: Attempt to access forbidden function 'io.open'
  Hint: File I/O is not allowed in pattern scripts
```

### Missing Function

**Error:**
```lua
-- No pattern function defined
local x = 5
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Script must define a 'pattern' function
  Hint: Add 'function pattern(x, y, z, ...) ... end' and return it
```

### Division by Zero

**Error:**
```lua
function pattern(x)
    return 10 / x  -- x might be 0
end
```

**Message:**
```
[Better Builder's Wands] Error in pattern 'test.lua':
  Line 2: Division by zero
  Hint: Check for zero before dividing (e.g., if x ~= 0 then ... end)
```

---

## Error Handler Implementation

**Location:** `src/main/java/portablejim/bbw/patterns/scripted/ErrorHandler.java`

```java
package portablejim.bbw.patterns.scripted;

public class ErrorHandler {
    
    /**
     * Format user-friendly error message
     */
    public static String formatError(ScriptException e, String patternName) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("[Better Builder's Wands] Error in pattern '")
          .append(patternName)
          .append("':\n");
        
        if (e.getLineNumber() > 0) {
            sb.append("  Line ").append(e.getLineNumber()).append(": ");
        } else {
            sb.append("  ");
        }
        
        sb.append(getErrorDescription(e)).append("\n");
        sb.append("  Hint: ").append(getHint(e));
        
        return sb.toString();
    }
    
    private static String getErrorDescription(ScriptException e) {
        String message = e.getMessage();
        
        // Clean up Lua error messages
        if (message.contains("attempt to call")) {
            return "Tried to call undefined or forbidden function";
        }
        if (message.contains("attempt to index")) {
            return "Tried to access undefined variable or field";
        }
        if (message.contains("timeout")) {
            return "Execution timeout (took too long)";
        }
        if (message.contains("division by zero")) {
            return "Division by zero";
        }
        if (message.contains("invalid return")) {
            return "Invalid return value (expected number or nil)";
        }
        
        return message;
    }
    
    private static String getHint(ScriptException e) {
        String message = e.getMessage().toLowerCase();
        
        if (message.contains("timeout")) {
            return "Simplify calculations, reduce loops, or lower noise octaves";
        }
        if (message.contains("io") || message.contains("file")) {
            return "File I/O is not allowed in pattern scripts";
        }
        if (message.contains("os")) {
            return "OS operations are not allowed in pattern scripts";
        }
        if (message.contains("return")) {
            return "Return a palette index (0-26) or nil for gaps";
        }
        if (message.contains("division")) {
            return "Check for zero before dividing (e.g., if x ~= 0 then)";
        }
        if (message.contains("function")) {
            return "Define pattern function: function pattern(x,y,z,...) end";
        }
        if (message.contains("syntax")) {
            return "Check that all blocks have matching 'end' keywords";
        }
        
        return "Check your Lua syntax and logic";
    }
    
    /**
     * Send error to player
     */
    public static void sendToPlayer(EntityPlayer player, ScriptException e, String patternName) {
        String message = formatError(e, patternName);
        
        // Split into multiple lines for chat
        for (String line : message.split("\n")) {
            player.addChatMessage(new ChatComponentText(line));
        }
    }
    
    /**
     * Log error to console
     */
    public static void logError(ScriptException e, String patternName) {
        String message = formatError(e, patternName);
        System.err.println(message);
        
        // Log full stack trace in debug mode
        if (isDebugMode()) {
            e.printStackTrace();
        }
    }
    
    private static boolean isDebugMode() {
        // Check config or system property
        return Boolean.getBoolean("bbw.debug");
    }
}
```

---

## Fallback Behavior

### Strategy: Fail Gracefully

When a pattern errors:
1. Log the error
2. Notify the player
3. Fall back to safe default
4. Continue operation (don't crash)

```java
public class ScriptedPattern implements IPlacementPattern {
    
    @Override
    public int sample(int x, int y, int z, int relX, int relY, int relZ,
                      List<PaletteEntry> palette, long worldSeed) {
        
        try {
            return executeScript(x, y, z, relX, relY, relZ, palette, worldSeed);
            
        } catch (ScriptException e) {
            // Handle error
            handleError(e);
            
            // Fallback to simple pattern
            return fallbackPattern(relX, relY, relZ, palette);
        }
    }
    
    private void handleError(ScriptException e) {
        // Log once to avoid spam
        if (!hasLoggedError) {
            ErrorHandler.logError(e, name);
            hasLoggedError = true;
        }
        
        // Notify player (rate-limited)
        if (shouldNotifyPlayer()) {
            ErrorHandler.sendToPlayer(currentPlayer, e, name);
            lastNotification = System.currentTimeMillis();
        }
    }
    
    private boolean shouldNotifyPlayer() {
        // Only notify once per 10 seconds
        return System.currentTimeMillis() - lastNotification > 10_000;
    }
    
    private int fallbackPattern(int relX, int relY, int relZ, List<PaletteEntry> palette) {
        // Simple alternating pattern as fallback
        if (palette.size() >= 2) {
            return (relX + relY + relZ) % 2;
        } else {
            return 0;
        }
    }
}
```

---

## Validation

### Pre-Compilation Validation

Check for common issues before compiling:

```java
public class ScriptValidator {
    
    /**
     * Validate script before compilation
     */
    public static ValidationResult validate(String source, String name) {
        List<String> warnings = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        
        // Check size
        if (source.length() > 100_000) {
            errors.add("Script too large: " + source.length() + " chars (max 100,000)");
        }
        
        // Check for pattern function
        if (!source.contains("function pattern")) {
            errors.add("Missing 'function pattern' definition");
        }
        
        // Check for return statement
        if (!source.contains("return")) {
            warnings.add("No return statement found - script should return the pattern function");
        }
        
        // Check for forbidden keywords
        checkForbiddenKeywords(source, warnings);
        
        // Check for common mistakes
        checkCommonMistakes(source, warnings);
        
        return new ValidationResult(warnings, errors);
    }
    
    private static void checkForbiddenKeywords(String source, List<String> warnings) {
        if (source.contains("io.")) {
            warnings.add("Script uses 'io' library (forbidden)");
        }
        if (source.contains("os.")) {
            warnings.add("Script uses 'os' library (forbidden)");
        }
        if (source.contains("require(") || source.contains("require ")) {
            warnings.add("Script uses 'require' (forbidden)");
        }
        if (source.contains("dofile(") || source.contains("loadfile(")) {
            warnings.add("Script tries to load files (forbidden)");
        }
    }
    
    private static void checkCommonMistakes(String source, List<String> warnings) {
        // Check for infinite loops (basic detection)
        if (source.matches(".*while\\s+true\\s+do.*") && !source.contains("break")) {
            warnings.add("Possible infinite loop detected (while true without break)");
        }
        
        // Check for very large numbers (possible typo)
        if (source.matches(".*\\d{10,}.*")) {
            warnings.add("Very large number detected - possible typo?");
        }
    }
    
    public static class ValidationResult {
        public final List<String> warnings;
        public final List<String> errors;
        
        public ValidationResult(List<String> warnings, List<String> errors) {
            this.warnings = warnings;
            this.errors = errors;
        }
        
        public boolean hasErrors() {
            return !errors.isEmpty();
        }
        
        public boolean hasWarnings() {
            return !warnings.isEmpty();
        }
    }
}
```

---

## Debug Mode

### Configuration

```java
public class ScriptConfig {
    public static boolean DEBUG_MODE = false;
    public static boolean VERBOSE_ERRORS = false;
    public static boolean SHOW_PERFORMANCE = false;
    
    public static void loadConfig(Configuration config) {
        DEBUG_MODE = config.getBoolean("debugMode", "scripting", false,
            "Enable debug mode for pattern scripts");
        
        VERBOSE_ERRORS = config.getBoolean("verboseErrors", "scripting", false,
            "Show full error stack traces");
        
        SHOW_PERFORMANCE = config.getBoolean("showPerformance", "scripting", false,
            "Show performance metrics for pattern execution");
    }
}
```

### Debug Output

```java
public class DebugLogger {
    
    public static void logExecution(String patternName, long executionTimeNs) {
        if (ScriptConfig.SHOW_PERFORMANCE) {
            double ms = executionTimeNs / 1_000_000.0;
            System.out.println(String.format("[BBW] Pattern '%s' executed in %.3f ms",
                patternName, ms));
        }
    }
    
    public static void logScriptDetails(CompiledScript script) {
        if (ScriptConfig.DEBUG_MODE) {
            System.out.println("[BBW] Compiled script: " + script.getName());
            System.out.println("  Compilation time: " + script.getCompilationTime() + "ms");
            System.out.println("  Bytecode size: " + script.getBytecodeSize() + " bytes");
        }
    }
}
```

---

## User Documentation

### Pattern Author Guide

Create comprehensive documentation for pattern authors:

**File:** `config/betterbuilderswands/patterns/examples/README.txt`

```
=====================================
Better Builder's Wands - Pattern Guide
=====================================

GETTING STARTED
---------------

Pattern scripts are written in Lua and define how blocks are placed.

Basic example:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        -- Simple checkerboard
        if (relX + relZ) % 2 == 0 then
            return 0  -- First palette slot
        else
            return 1  -- Second palette slot
        end
    end
    
    return pattern


PARAMETERS
----------

Your pattern function receives these parameters:

- x, y, z: World coordinates (where the block will be placed)
- relX, relY, relZ: Position relative to starting block (0-based)
- palette: API for accessing your wand's palette
- noise: API for noise functions (perlin, simplex, etc.)
- seed: Random seed for this pattern


RETURN VALUE
------------

Return a palette index (0-26) or nil:
- 0, 1, 2, ...: Use block from that palette slot
- nil: Skip this block (create a gap)


COMMON PATTERNS
---------------

Checkerboard:
    return (relX + relZ) % 2

Random mix:
    return math.random(0, palette.size() - 1)

Noise-based:
    local value = noise.perlin(x * 0.1, z * 0.1)
    return value > 0 and 0 or 1

Circular:
    local dist = math.sqrt(relX*relX + relZ*relZ)
    return dist < 10 and 0 or 1


AVAILABLE FUNCTIONS
-------------------

Math: sin, cos, tan, abs, floor, ceil, min, max, sqrt, pow, random

Noise: 
  - noise.perlin(x, z)
  - noise.simplex(x, z)
  - noise.fbm(x, z, octaves)
  - noise.voronoi(x, z)

Palette:
  - palette.size()
  - palette.getWeight(index)
  - palette.pickWeighted()


TIPS
----

1. Use small multipliers for smooth noise (e.g., x * 0.1)
2. Test your pattern on small builds first
3. Avoid infinite loops - they will timeout
4. Use math.floor() to convert noise to palette indices
5. Check palette.size() before accessing specific slots


TROUBLESHOOTING
---------------

"Execution timeout":
  → Your pattern is too complex. Simplify calculations.

"Invalid return type":
  → Return a number or nil, not string/table/etc.

"Forbidden function":
  → You tried to use io, os, or other blocked functions.


MORE EXAMPLES
-------------

See the other .lua files in this directory for more examples!
```

---

## Next: Testing Plan

See `08_TESTING_PLAN.md` for comprehensive testing strategy.
