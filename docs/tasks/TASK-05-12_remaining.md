# TASK-05: Example Pattern Scripts

## Status
- [ ] Not Started | [ ] In Progress | [x] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 1 day | **Actual:** 1 day

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/04_API_DESIGN.md` (complete file)
     - Pattern function signature
     - All API functions (noise, util, palette)
     - Example patterns section
     - Best practices

2. **RECOMMENDED:**
   - `SCRIPTED_PATTERN_SPEC.md` (section: 5. EXAMPLE PATTERNS)
     - Additional pattern ideas
   - Basic Lua syntax guide (if unfamiliar)

**Estimated Reading Time:** 30 minutes

---

## Dependencies
**Input:** Lua API specification | **Output:** 5+ .lua example files + README | **Depends On:** None

## Description
Create example pattern scripts demonstrating API usage. Can be written before implementation as reference specs.

## Requirements
Create these patterns:
1. **checkerboard.lua** - Simple alternating pattern
2. **natural_stone.lua** - Noise-based stone mixture
3. **ripples.lua** - Concentric circles with sine wave
4. **bricks.lua** - Brick pattern with mortar
5. **voronoi_cells.lua** - Voronoi/cellular pattern
6. **README.txt** - Pattern authoring guide

## Implementation
**Location:** `src/main/resources/patterns/examples/`

Example structure:
```lua
--[[
    Pattern: Checkerboard
    Description: Simple alternating pattern
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return (relX + relZ) % 2
end

return pattern
```

## Acceptance Criteria
- [x] 5+ working example patterns
- [x] Each pattern well-commented
- [x] README with usage guide
- [x] Patterns demonstrate different techniques
- [ ] Patterns tested once engine ready

**Reference:** docs/implementation/04_API_DESIGN.md (examples section)
**Priority:** LOW | **Last Modified:** 2026-08-06

---

# TASK-07: Sandbox Security Layer

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 2 days | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/03_SANDBOX.md` (complete file)
     - Security model and threat model
     - Sandbox implementation details
     - Instruction counting mechanism
     - Memory limiting strategies
     - All security test cases

2. **CRITICAL:**
   - `SCRIPTED_PATTERN_SPEC.md` (section: 4. SECURITY MODEL)
     - Understand what we're protecting against
     - Execution limits rationale

**Estimated Reading Time:** 45 minutes

**⚠️ SECURITY CRITICAL:** This task prevents malicious code execution. Read thoroughly and follow all security guidelines.

---

## Dependencies
**Input:** LuaJ, ScriptEngine | **Output:** ScriptSandbox.java, InstructionCounter.java | **Depends On:** TASK-01

## Description
Implement security sandbox to prevent malicious scripts from accessing files, network, or causing DoS.

## Requirements
- Remove dangerous Lua libraries (io, os, debug, etc.)
- Instruction counting with timeout (5ms limit)
- Whitelist safe functions only
- Prevent infinite loops
- Memory usage monitoring
- Thread-local execution contexts

## Implementation
**Files:**
- `ScriptSandbox.java` - Main sandbox logic
- `InstructionCounter.java` - Timeout enforcement
- `MemoryGuard.java` - Memory limits

Key features:
```java
public class InstructionCounter extends LuaValue {
    private static final long MAX_TIME_MS = 5;
    
    @Override
    public void call(LuaValue arg1, LuaValue arg2) {
        // Check timeout every 1000 instructions
        if (elapsed > MAX_TIME_MS) {
            throw new LuaError("Execution timeout");
        }
    }
}
```

## Acceptance Criteria
- [ ] File I/O blocked
- [ ] OS access blocked
- [ ] Network blocked
- [ ] Timeout enforced
- [ ] Security tests pass
- [ ] No sandbox escapes

## Testing
All security tests must pass:
- testFileIOBlocked()
- testOSAccessBlocked()
- testInfiniteLoopTimeout()
- testRequireBlocked()
- testMemoryLimits()

**Reference:** docs/implementation/03_SANDBOX.md
**Priority:** CRITICAL | **Last Modified:** 2026-08-06

---

# TASK-08: API Integration & Binding

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 1 day | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/04_API_DESIGN.md` (sections: NoiseAPI, PaletteAPI, UtilAPI)
     - API wrapper design
     - Java-to-Lua binding approach
   - `docs/implementation/02_SCRIPT_ENGINE.md` (section: API Binding)
     - How to bind APIs to Lua globals
     - CoerceJavaToLua usage

2. **REVIEW COMPLETED WORK:**
   - TASK-02, TASK-03, TASK-04 implementation
   - Understand the interfaces you're wrapping

**Estimated Reading Time:** 30 minutes

---

## Dependencies
**Depends On:** TASK-02, TASK-03, TASK-04, TASK-06, TASK-07

## Description
Integrate all APIs (Noise, Util, Palette) with ScriptEngine and bind to Lua globals.

## Requirements
- Create NoiseAPI wrapper using PerlinNoise, SimplexNoise, VoronoiNoise
- Bind APIs to Lua globals: `noise`, `util`, `palette`
- Ensure proper Java-to-Lua type conversion
- Test API calls from Lua scripts

## Implementation
```java
public class NoiseAPI {
    private final PerlinNoise perlin;
    private final SimplexNoise simplex;
    private final VoronoiNoise voronoi;
    
    public double perlin(double x, double z) {
        return perlin.noise(x, z);
    }
    // etc.
}

// In ScriptEngine:
globals.set("noise", CoerceJavaToLua.coerce(new NoiseAPI(seed)));
globals.set("util", CoerceJavaToLua.coerce(new UtilAPI()));
```

## Acceptance Criteria
- [ ] NoiseAPI wraps all noise functions
- [ ] All APIs bound to Lua globals
- [ ] Lua can call API methods
- [ ] Return values convert correctly
- [ ] Integration tests pass

**Priority:** HIGH | **Last Modified:** 2026-08-06

---

# TASK-09: ScriptedPattern Implementation

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 1 day | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - Existing `IPlacementPattern` interface in codebase
     - Understand the contract you're implementing
   - `docs/implementation/02_SCRIPT_ENGINE.md` (section: ScriptedPattern Implementation)
     - Integration approach
     - Error handling strategy
     - Fallback behavior

2. **RECOMMENDED:**
   - `docs/implementation/07_ERROR_HANDLING.md` (section: Fallback Behavior)
     - How to gracefully degrade on errors
   - How existing JSON patterns implement IPlacementPattern

**Estimated Reading Time:** 30 minutes

**Key Concept:** This is the bridge between the wand system and your scripting engine.

---

## Dependencies
**Depends On:** TASK-08

## Description
Implement IPlacementPattern interface using ScriptEngine. Bridge between wand system and Lua scripts.

## Requirements
- Implement IPlacementPattern.sample()
- Execute script for each block position
- Handle errors gracefully with fallback
- Integrate with existing wand system

## Implementation
```java
public class ScriptedPattern implements IPlacementPattern {
    private final CompiledScript script;
    private final ScriptEngine engine;
    
    @Override
    public int sample(int x, int y, int z, int relX, int relY, int relZ,
                      List<PaletteEntry> palette, long worldSeed) {
        try {
            PaletteAPI paletteAPI = new PaletteAPI(palette, worldSeed);
            NoiseAPI noiseAPI = new NoiseAPI(worldSeed);
            
            return engine.executePattern(script, x, y, z, relX, relY, relZ,
                paletteAPI, noiseAPI, worldSeed);
        } catch (ScriptException e) {
            handleError(e);
            return fallback(relX, relZ, palette);
        }
    }
}
```

## Acceptance Criteria
- [ ] Implements IPlacementPattern
- [ ] Executes scripts correctly
- [ ] Error handling with fallback
- [ ] Integration with wand system
- [ ] End-to-end test passes

**Priority:** HIGH | **Last Modified:** 2026-08-06

---

# TASK-10: Pattern Loader & Registry

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 1.5 days | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/06_PATTERN_LOADER.md` (complete file)
     - File discovery strategy
     - Pattern loading and compilation
     - Cache implementation
     - Hot reload mechanism
     - Registry integration

2. **REVIEW EXISTING CODE:**
   - Existing pattern registry/loading system
     - Understand how JSON patterns are loaded
     - See where to integrate Lua patterns

**Estimated Reading Time:** 40 minutes

**Important:** This task integrates with existing mod systems - study the current implementation first.

---

## Dependencies
**Depends On:** TASK-08

## Description
Load .lua files from disk, compile, cache, and register with pattern system.

## Requirements
- Discover .lua files in config/betterbuilderswands/patterns/
- Load and compile scripts
- Cache compiled scripts (invalidate on file change)
- Register with existing pattern registry
- Hot reload support (optional)

## Implementation
```java
public class PatternScriptLoader {
    public List<File> discoverPatterns() {
        // Recursively find .lua files
    }
    
    public ScriptedPattern loadPattern(String name) {
        File file = findPattern(name);
        CompiledScript cached = cache.get(file);
        if (cached != null) return new ScriptedPattern(cached);
        
        String source = readFile(file);
        CompiledScript compiled = engine.compile(source, name);
        cache.put(file, compiled);
        return new ScriptedPattern(compiled);
    }
}
```

## Acceptance Criteria
- [ ] Discovers all .lua files
- [ ] Loads and compiles patterns
- [ ] Caching works correctly
- [ ] Cache invalidates on file change
- [ ] Integrates with pattern registry
- [ ] Error handling for missing/invalid files

**Priority:** HIGH | **Last Modified:** 2026-08-06

---

# TASK-11: Documentation & User Guide

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 1 day | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/07_ERROR_HANDLING.md` (section: User Documentation)
     - Pattern Author Guide structure
     - What users need to know
     - Common troubleshooting
   - `docs/implementation/04_API_DESIGN.md` (complete file)
     - All API functions to document
     - Usage examples to include

2. **RECOMMENDED:**
   - TASK-05 example patterns (once written)
     - Use as documentation examples
   - `SCRIPTED_PATTERN_SPEC.md` (section: 7. USER EXPERIENCE)
     - User-facing design principles

**Estimated Reading Time:** 30 minutes

**Goal:** Make pattern authoring accessible to non-experts while providing depth for advanced users.

---

## Dependencies
**Depends On:** None (can start anytime)

## Description
Write user-facing documentation for pattern authors.

## Requirements
Create documentation:
1. Pattern authoring guide (README.txt in examples/)
2. API reference (Lua functions)
3. Troubleshooting guide (common errors)
4. JavaDoc for all public APIs
5. Code comments

## Deliverables
- Pattern authoring guide with examples
- API function reference
- Error message explanations
- Tips and best practices
- Troubleshooting section

**Priority:** MEDIUM | **Last Modified:** 2026-08-06

---

# TASK-12: Testing Infrastructure

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 2 days | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/08_TESTING_PLAN.md` (complete file)
     - Complete testing strategy
     - Test pyramid approach
     - Unit, integration, and E2E test requirements
     - Performance benchmark specifications
     - Security test cases

2. **SKIM ALL IMPLEMENTATION DOCS:**
   - 01-07 implementation docs (testing sections)
     - Understand what each component needs tested
     - See specific test cases required

**Estimated Reading Time:** 60 minutes (but ongoing throughout development)

**Note:** This task evolves as implementation progresses. Tests should be written alongside features.

**Key Targets:**
- 85% code coverage
- All security tests pass
- Performance benchmarks meet targets

---

## Dependencies
**Depends On:** None (can start anytime, evolves with implementation)

## Description
Set up comprehensive testing: unit, integration, security, performance.

## Requirements
- Unit tests for all components (80% coverage target)
- Integration tests for full execution flow
- Security tests for sandbox
- Performance benchmarks
- CI/CD configuration

## Test Categories
1. **Unit Tests** (200+ tests)
   - ScriptEngine
   - Noise functions
   - APIs
   - Sandbox

2. **Integration Tests** (30+ tests)
   - Full pattern execution
   - Error handling
   - Caching

3. **Security Tests** (20+ tests)
   - All sandbox restrictions
   - Timeout enforcement

4. **Performance Tests** (10+ benchmarks)
   - Execution speed
   - Compilation speed
   - Memory usage

## Acceptance Criteria
- [ ] 85% code coverage achieved
- [ ] All unit tests pass
- [ ] Security tests pass
- [ ] Performance benchmarks meet targets
- [ ] CI pipeline configured

**Priority:** HIGH | **Last Modified:** 2026-08-06
