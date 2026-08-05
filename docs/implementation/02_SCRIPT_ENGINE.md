# Script Engine Implementation

## LuaJ Integration

### Dependency Setup

**build.gradle:**
```groovy
dependencies {
    compile 'org.luaj:luaj-jse:3.0.1'
    // Existing dependencies...
}
```

### Core ScriptEngine Class

**Purpose:** Wrapper around LuaJ that provides:
- Script compilation
- Execution environment
- API binding
- Resource management

**Location:** `src/main/java/portablejim/bbw/patterns/scripted/ScriptEngine.java`

---

## Architecture

```
┌─────────────────────────────────────────┐
│ ScriptEngine                            │
├─────────────────────────────────────────┤
│                                         │
│  + compile(script: String): CompiledScript
│  + execute(script, params): Object     │
│  + bindAPI(globals: Globals)           │
│  + reset()                              │
│                                         │
│  Private:                               │
│  - globals: Globals (LuaJ)             │
│  - sandbox: ScriptSandbox              │
│  - compiler: LuaCompiler               │
│                                         │
└─────────────────────────────────────────┘
```

---

## Implementation Details

### 1. Initialization

```java
public class ScriptEngine {
    private final Globals globals;
    private final ScriptSandbox sandbox;
    private final ScriptTimeout timeout;
    
    public ScriptEngine() {
        // Create sandboxed globals
        this.globals = JsePlatform.standardGlobals();
        
        // Apply sandbox restrictions
        this.sandbox = new ScriptSandbox();
        this.sandbox.apply(globals);
        
        // Setup timeout
        this.timeout = new ScriptTimeout(5); // 5ms per call
        
        // Bind our API
        bindCustomAPI();
    }
    
    private void bindCustomAPI() {
        // Bind noise functions
        globals.set("noise", CoerceJavaToLua.coerce(new NoiseAPI()));
        
        // Bind util functions
        globals.set("util", CoerceJavaToLua.coerce(new UtilAPI()));
        
        // Remove unsafe functions
        globals.set("dofile", LuaValue.NIL);
        globals.set("loadfile", LuaValue.NIL);
        globals.set("require", LuaValue.NIL);
        globals.set("module", LuaValue.NIL);
        globals.set("io", LuaValue.NIL);
        globals.set("os", LuaValue.NIL);
        globals.set("package", LuaValue.NIL);
        globals.set("debug", LuaValue.NIL);
    }
}
```

### 2. Script Compilation

```java
public class CompiledScript {
    private final LuaFunction function;
    private final String scriptName;
    private final long compiledAt;
    
    public CompiledScript(LuaFunction function, String scriptName) {
        this.function = function;
        this.scriptName = scriptName;
        this.compiledAt = System.currentTimeMillis();
    }
    
    public LuaValue call(LuaValue... args) throws ScriptException {
        try {
            return function.call(args);
        } catch (LuaError e) {
            throw new ScriptException(scriptName, e);
        }
    }
}

public CompiledScript compile(String script, String name) throws ScriptException {
    try {
        // Parse and compile
        LuaValue chunk = globals.load(script, name);
        
        // Execute to get the pattern function
        LuaValue result = chunk.call();
        
        if (!result.isfunction()) {
            throw new ScriptException(name, 
                "Script must define a 'pattern' function");
        }
        
        return new CompiledScript(result.checkfunction(), name);
        
    } catch (LuaError e) {
        throw new ScriptException(name, "Compilation failed", e);
    }
}
```

### 3. Script Execution

```java
public int executePattern(
    CompiledScript script,
    int x, int y, int z,
    int relX, int relY, int relZ,
    PaletteAPI palette,
    long seed
) throws ScriptException {
    
    // Start timeout monitor
    timeout.start();
    
    try {
        // Prepare arguments
        LuaValue[] args = new LuaValue[] {
            LuaValue.valueOf(x),
            LuaValue.valueOf(y),
            LuaValue.valueOf(z),
            LuaValue.valueOf(relX),
            LuaValue.valueOf(relY),
            LuaValue.valueOf(relZ),
            CoerceJavaToLua.coerce(palette),
            CoerceJavaToLua.coerce(globals.get("noise")),
            LuaValue.valueOf(seed)
        };
        
        // Execute function
        LuaValue result = script.call(args);
        
        // Handle return value
        if (result.isnil()) {
            return -1; // Gap (no block)
        } else if (result.isnumber()) {
            return result.toint();
        } else {
            throw new ScriptException(script.scriptName,
                "Invalid return type: " + result.typename());
        }
        
    } finally {
        timeout.stop();
    }
}
```

---

## Script Format

### Expected Lua Structure

```lua
-- pattern.lua
-- This is the main pattern function that gets called for each block

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- x, y, z: world coordinates (integers)
    -- relX, relY, relZ: relative to pattern origin
    -- palette: palette API object
    -- noise: noise API object
    -- seed: pattern seed (number)
    
    -- Return palette index (0-26) or nil for gap
    return 0
end

-- Return the function
return pattern
```

### Alternative: Global Function

```lua
-- pattern.lua
-- Define pattern as global function

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return 0
end
```

**Decision:** Use explicit return (first version) for clarity.

---

## Compilation Caching

### Strategy

1. **Cache compiled scripts** by file path + modification time
2. **Invalidate on file change**
3. **Limit cache size** to prevent memory bloat

```java
public class ScriptCache {
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private static final int MAX_CACHE_SIZE = 100;
    
    private static class CacheEntry {
        final CompiledScript script;
        final long fileModTime;
        final long lastAccess;
        
        CacheEntry(CompiledScript script, long fileModTime) {
            this.script = script;
            this.fileModTime = fileModTime;
            this.lastAccess = System.currentTimeMillis();
        }
    }
    
    public CompiledScript get(File scriptFile, ScriptEngine engine) {
        String path = scriptFile.getAbsolutePath();
        long modTime = scriptFile.lastModified();
        
        CacheEntry entry = cache.get(path);
        
        // Check if cached and still valid
        if (entry != null && entry.fileModTime == modTime) {
            entry.lastAccess = System.currentTimeMillis();
            return entry.script;
        }
        
        // Compile and cache
        try {
            String source = readFile(scriptFile);
            CompiledScript compiled = engine.compile(source, scriptFile.getName());
            
            // Evict old entries if cache full
            if (cache.size() >= MAX_CACHE_SIZE) {
                evictOldest();
            }
            
            cache.put(path, new CacheEntry(compiled, modTime));
            return compiled;
            
        } catch (IOException | ScriptException e) {
            throw new RuntimeException("Failed to compile script", e);
        }
    }
    
    private void evictOldest() {
        String oldest = cache.entrySet().stream()
            .min(Comparator.comparing(e -> e.getValue().lastAccess))
            .map(Map.Entry::getKey)
            .orElse(null);
        
        if (oldest != null) {
            cache.remove(oldest);
        }
    }
}
```

---

## Error Handling

### ScriptException

```java
public class ScriptException extends Exception {
    private final String scriptName;
    private final int lineNumber;
    private final String details;
    
    public ScriptException(String scriptName, String message) {
        super(message);
        this.scriptName = scriptName;
        this.lineNumber = -1;
        this.details = null;
    }
    
    public ScriptException(String scriptName, String message, LuaError cause) {
        super(message, cause);
        this.scriptName = scriptName;
        this.lineNumber = extractLineNumber(cause);
        this.details = cause.getMessage();
    }
    
    private int extractLineNumber(LuaError error) {
        // Parse line number from LuaError message
        // Format: "script.lua:5: error message"
        String msg = error.getMessage();
        if (msg != null && msg.contains(":")) {
            String[] parts = msg.split(":");
            if (parts.length >= 2) {
                try {
                    return Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        }
        return -1;
    }
    
    public String getUserMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("[Better Builder's Wands] Error in pattern '")
          .append(scriptName)
          .append("':\n");
        
        if (lineNumber > 0) {
            sb.append("  Line ").append(lineNumber).append(": ");
        } else {
            sb.append("  ");
        }
        
        sb.append(getMessage());
        
        if (details != null) {
            sb.append("\n  Details: ").append(details);
        }
        
        return sb.toString();
    }
}
```

---

## Thread Safety

### Considerations

1. **LuaJ Globals are NOT thread-safe**
2. **Pattern calculation may be async**
3. **Need thread-local or pooled engines**

### Solution: Engine Pool

```java
public class ScriptEnginePool {
    private final Queue<ScriptEngine> pool = new ConcurrentLinkedQueue<>();
    private final int maxPoolSize = Runtime.getRuntime().availableProcessors();
    private final AtomicInteger currentSize = new AtomicInteger(0);
    
    public ScriptEngine acquire() {
        ScriptEngine engine = pool.poll();
        
        if (engine == null && currentSize.get() < maxPoolSize) {
            currentSize.incrementAndGet();
            engine = new ScriptEngine();
        }
        
        if (engine == null) {
            // Pool exhausted, create temporary
            return new ScriptEngine();
        }
        
        return engine;
    }
    
    public void release(ScriptEngine engine) {
        if (currentSize.get() <= maxPoolSize) {
            pool.offer(engine);
        }
    }
}
```

---

## Performance Optimizations

### 1. JIT Compilation
LuaJ automatically JIT-compiles hot code paths. No special action needed.

### 2. Function Reuse
Don't recompile scripts every time - use the cache.

### 3. Minimize Object Creation
Reuse LuaValue objects where possible.

### 4. Batch Execution
Execute multiple block calculations in one script context if possible.

---

## Testing

### Unit Tests

```java
public class ScriptEngineTest {
    
    @Test
    public void testSimpleScript() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        CompiledScript script = engine.compile(
            "function pattern() return 5 end; return pattern",
            "test.lua"
        );
        
        int result = engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
        assertEquals(5, result);
    }
    
    @Test(expected = ScriptException.class)
    public void testInvalidReturn() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        CompiledScript script = engine.compile(
            "function pattern() return 'hello' end; return pattern",
            "test.lua"
        );
        
        engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
    }
    
    @Test
    public void testNilReturn() throws Exception {
        ScriptEngine engine = new ScriptEngine();
        CompiledScript script = engine.compile(
            "function pattern() return nil end; return pattern",
            "test.lua"
        );
        
        int result = engine.executePattern(script, 0,0,0, 0,0,0, null, 0);
        assertEquals(-1, result); // Gap
    }
}
```

---

## Next: Sandbox Implementation

See `03_SANDBOX.md` for security details.
