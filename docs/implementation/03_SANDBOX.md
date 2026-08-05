# Sandbox Implementation

## Security Model

### Threat Model

**What we're protecting against:**
1. ❌ File system access (reading/writing files)
2. ❌ Network access (HTTP requests, sockets)
3. ❌ Java class access (reflection, class loading)
4. ❌ Infinite loops (CPU exhaustion)
5. ❌ Memory exhaustion (OOM attacks)
6. ❌ Global state modification
7. ❌ Side effects (modifying world, entities)

**What we allow:**
1. ✅ Math operations
2. ✅ Conditional logic
3. ✅ Loops (with iteration limits)
4. ✅ Local variables
5. ✅ Whitelisted function calls
6. ✅ Read-only access to provided APIs

---

## ScriptSandbox Implementation

**Location:** `src/main/java/portablejim/bbw/patterns/scripted/ScriptSandbox.java`

```java
public class ScriptSandbox {
    
    /**
     * Apply sandbox restrictions to Lua globals
     */
    public void apply(Globals globals) {
        // Remove dangerous libraries
        removeDangerousLibraries(globals);
        
        // Whitelist safe math functions
        whitelistMathLibrary(globals);
        
        // Add custom safe functions
        addSafeFunctions(globals);
        
        // Install instruction hook for timeout/loop detection
        installInstructionHook(globals);
    }
    
    private void removeDangerousLibraries(Globals globals) {
        // Remove file I/O
        globals.set("io", LuaValue.NIL);
        globals.set("dofile", LuaValue.NIL);
        globals.set("loadfile", LuaValue.NIL);
        
        // Remove OS access
        globals.set("os", LuaValue.NIL);
        
        // Remove package/module system
        globals.set("require", LuaValue.NIL);
        globals.set("module", LuaValue.NIL);
        globals.set("package", LuaValue.NIL);
        
        // Remove debug library
        globals.set("debug", LuaValue.NIL);
        
        // Remove potentially dangerous string functions
        LuaValue string = globals.get("string");
        if (string.istable()) {
            string.set("dump", LuaValue.NIL); // Can expose bytecode
        }
    }
    
    private void whitelistMathLibrary(Globals globals) {
        // Math library is mostly safe, but limit random
        LuaValue math = globals.get("math");
        if (math.istable()) {
            // Keep: sin, cos, tan, abs, floor, ceil, min, max, sqrt, pow
            // These are all safe
            
            // Wrap math.random to use pattern seed instead of global random
            LuaValue oldRandom = math.get("random");
            math.set("random", new SeedableRandom());
        }
    }
    
    private void addSafeFunctions(Globals globals) {
        // Add our custom APIs
        // (Done in ScriptEngine.bindCustomAPI)
    }
    
    private void installInstructionHook(Globals globals) {
        // Install hook to count instructions and enforce timeout
        InstructionCounter counter = new InstructionCounter();
        globals.setInstructionHook(counter);
    }
}
```

---

## Instruction Counting & Timeout

### InstructionCounter

```java
/**
 * Counts Lua instructions and enforces timeout
 */
public class InstructionCounter extends LuaValue {
    private static final ThreadLocal<ExecutionContext> context = new ThreadLocal<>();
    
    private static final int MAX_INSTRUCTIONS = 1_000_000; // 1M instructions
    private static final long MAX_TIME_MS = 5; // 5ms timeout
    
    public static class ExecutionContext {
        long startTime;
        int instructionCount;
        boolean timedOut;
        
        public void reset() {
            startTime = System.nanoTime();
            instructionCount = 0;
            timedOut = false;
        }
    }
    
    public static void beginExecution() {
        ExecutionContext ctx = context.get();
        if (ctx == null) {
            ctx = new ExecutionContext();
            context.set(ctx);
        }
        ctx.reset();
    }
    
    public static void endExecution() {
        ExecutionContext ctx = context.get();
        if (ctx != null) {
            ctx.reset();
        }
    }
    
    @Override
    public void call(LuaValue arg1, LuaValue arg2) {
        ExecutionContext ctx = context.get();
        if (ctx == null) return;
        
        // Increment instruction count
        ctx.instructionCount++;
        
        // Check timeout every 1000 instructions (performance optimization)
        if (ctx.instructionCount % 1000 == 0) {
            long elapsed = System.nanoTime() - ctx.startTime;
            long elapsedMs = elapsed / 1_000_000;
            
            if (elapsedMs > MAX_TIME_MS) {
                ctx.timedOut = true;
                throw new LuaError("Execution timeout (" + elapsedMs + "ms exceeded " + MAX_TIME_MS + "ms limit)");
            }
        }
        
        // Check instruction limit
        if (ctx.instructionCount > MAX_INSTRUCTIONS) {
            throw new LuaError("Instruction limit exceeded (" + MAX_INSTRUCTIONS + " instructions)");
        }
    }
    
    public static boolean hasTimedOut() {
        ExecutionContext ctx = context.get();
        return ctx != null && ctx.timedOut;
    }
}
```

### Usage in ScriptEngine

```java
public int executePattern(CompiledScript script, ...) throws ScriptException {
    InstructionCounter.beginExecution();
    try {
        // Execute script
        LuaValue result = script.call(args);
        return processResult(result);
        
    } catch (LuaError e) {
        if (InstructionCounter.hasTimedOut()) {
            throw new ScriptException(script.scriptName, 
                "Execution timeout - simplify your calculations", e);
        }
        throw new ScriptException(script.scriptName, "Runtime error", e);
        
    } finally {
        InstructionCounter.endExecution();
    }
}
```

---

## Memory Limiting

### Strategy

LuaJ doesn't provide direct memory limiting, but we can:
1. Limit script compilation size
2. Limit table sizes
3. Detect memory growth

### Implementation

```java
public class MemoryGuard {
    private static final long MAX_SCRIPT_SIZE = 100_000; // 100KB source code
    private static final int MAX_TABLE_SIZE = 10_000; // entries
    
    /**
     * Check if script source is within size limit
     */
    public static void checkScriptSize(String source) throws ScriptException {
        if (source.length() > MAX_SCRIPT_SIZE) {
            throw new ScriptException("unknown", 
                "Script too large: " + source.length() + " chars (max " + MAX_SCRIPT_SIZE + ")");
        }
    }
    
    /**
     * Wrap LuaTable to enforce size limits
     */
    public static class LimitedTable extends LuaTable {
        @Override
        public void set(LuaValue key, LuaValue value) {
            if (this.length() >= MAX_TABLE_SIZE) {
                throw new LuaError("Table size limit exceeded");
            }
            super.set(key, value);
        }
    }
}
```

---

## API Access Control

### Principle: Whitelist Only

Only expose what's explicitly needed. Everything else is forbidden.

### Allowed Globals

```java
public class AllowedGlobals {
    
    public static Set<String> ALLOWED = new HashSet<>(Arrays.asList(
        // Basic
        "assert", "error", "type", "tonumber", "tostring",
        "pairs", "ipairs", "next",
        "select", "unpack",
        
        // Math (all safe)
        "math",
        
        // String (mostly safe)
        "string",
        
        // Table
        "table",
        
        // Custom APIs
        "noise",
        "util"
    ));
    
    public static void enforceWhitelist(Globals globals) {
        // Iterate through all globals and remove non-whitelisted
        LuaValue key = LuaValue.NIL;
        while (true) {
            Varargs n = globals.next(key);
            if ((key = n.arg1()).isnil())
                break;
            
            String name = key.tojstring();
            if (!ALLOWED.contains(name)) {
                globals.set(key, LuaValue.NIL);
            }
        }
    }
}
```

---

## Java Class Access Prevention

### The Problem

LuaJ can potentially access Java classes via:
```lua
local File = luajava.bindClass("java.io.File")
local f = File.new("/etc/passwd")
```

### Solution: Remove LuaJava Bridge

```java
public void removeLuaJavaBridge(Globals globals) {
    // Remove luajava if present
    globals.set("luajava", LuaValue.NIL);
    
    // Remove Java-related metatables
    LuaValue mt = globals.getmetatable();
    if (mt != null && mt.istable()) {
        mt.set("__index", LuaValue.NIL);
    }
}
```

### Additional: Custom ClassLoader Restrictions

```java
public class SandboxedGlobals extends Globals {
    
    @Override
    public Class<?> classForName(String className) throws ClassNotFoundException {
        // Only allow our whitelisted classes
        if (className.startsWith("portablejim.bbw.patterns.scripted.api.")) {
            return super.classForName(className);
        }
        throw new ClassNotFoundException("Access to class '" + className + "' forbidden");
    }
}
```

---

## Side Effect Prevention

### Immutable Input Objects

All objects passed to Lua must be read-only.

```java
public class PaletteAPI {
    private final List<PaletteEntry> entries;
    private final Random random;
    
    public PaletteAPI(List<PaletteEntry> entries, long seed) {
        this.entries = Collections.unmodifiableList(entries);
        this.random = new Random(seed);
    }
    
    // Read-only methods
    public int size() {
        return entries.size();
    }
    
    public int getWeight(int index) {
        if (index < 0 || index >= entries.size()) {
            return 0;
        }
        return entries.get(index).stackSize;
    }
    
    public int pickWeighted() {
        // Weighted random selection
        int totalWeight = entries.stream()
            .mapToInt(e -> e.stackSize)
            .sum();
        
        int rand = random.nextInt(totalWeight);
        int cumulative = 0;
        
        for (int i = 0; i < entries.size(); i++) {
            cumulative += entries.get(i).stackSize;
            if (rand < cumulative) {
                return i;
            }
        }
        
        return 0;
    }
    
    // NO SETTERS - READ-ONLY
}
```

### World State Isolation

Scripts receive:
- ✅ Block coordinates (primitives - safe)
- ✅ Palette API (immutable)
- ✅ Noise functions (pure functions)
- ❌ World object
- ❌ Player object
- ❌ Entity access

---

## Testing Security

### Security Test Suite

```java
public class SandboxSecurityTest {
    
    @Test(expected = LuaError.class)
    public void testFileAccess_Blocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious = 
            "function pattern()\n" +
            "    local f = io.open('/etc/passwd', 'r')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(malicious, "test.lua");
        engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = ScriptException.class)
    public void testInfiniteLoop_Timeout() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious = 
            "function pattern()\n" +
            "    while true do end\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(malicious, "test.lua");
        engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = LuaError.class)
    public void testOSAccess_Blocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious = 
            "function pattern()\n" +
            "    os.execute('rm -rf /')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(malicious, "test.lua");
        engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test(expected = LuaError.class)
    public void testJavaClassAccess_Blocked() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String malicious = 
            "function pattern()\n" +
            "    local File = luajava.bindClass('java.io.File')\n" +
            "    return 0\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(malicious, "test.lua");
        engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test
    public void testMathLibrary_Allowed() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String safe = 
            "function pattern(x)\n" +
            "    return math.floor(math.sin(x) * 10)\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(safe, "test.lua");
        int result = engine.executePattern(script, 5,0,0, 0,0,0, null, 0);
        // Should execute without error
        assertTrue(result >= -10 && result <= 10);
    }
    
    @Test
    public void testNoiseAPI_Allowed() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        String safe = 
            "function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)\n" +
            "    local value = noise.perlin(x, z)\n" +
            "    return value > 0 and 0 or 1\n" +
            "end\n" +
            "return pattern";
        
        CompiledScript script = engine.compile(safe, "test.lua");
        int result = engine.executePattern(script, 5,0,7, 0,0,0, createTestPalette(), 0);
        assertTrue(result == 0 || result == 1);
    }
}
```

---

## Security Checklist

Before release, verify:

- [ ] File I/O blocked (io library removed)
- [ ] OS access blocked (os library removed)
- [ ] Network access blocked (no socket library)
- [ ] Java class loading blocked (luajava removed)
- [ ] Reflection blocked (debug library removed)
- [ ] Timeout enforcement working (instruction counter)
- [ ] Memory limits enforced (script size, table size)
- [ ] Global state immutable (only local variables allowed)
- [ ] Input objects read-only (no setters exposed)
- [ ] Error messages don't leak system info
- [ ] All security tests passing
- [ ] Code review by second developer
- [ ] Penetration testing attempt

---

## Incident Response Plan

If a sandbox escape is discovered:

1. **Immediate:** Disable scripted patterns (add config flag)
2. **24 hours:** Investigate and patch vulnerability
3. **48 hours:** Release hotfix update
4. **1 week:** Conduct security audit, add regression test
5. **Public:** Disclose vulnerability responsibly after patch deployed

---

## Next: API Design

See `04_API_DESIGN.md` for exposed Lua API details.
