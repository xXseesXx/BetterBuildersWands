# Lua-Based Scripted Pattern System - Implementation Plan
## Overview

This document outlines the complete implementation plan for adding Lua-based scripted patterns to Better Builder's Wands for Minecraft 1.7.10.

---

## Project Structure

```
src/main/java/portablejim/bbw/
├── core/
│   └── WandWorker.java (existing - minimal changes)
├── patterns/
│   ├── IPlacementPattern.java (existing interface)
│   ├── scripted/
│   │   ├── ScriptedPattern.java (NEW - implements IPlacementPattern)
│   │   ├── ScriptEngine.java (NEW - Lua engine wrapper)
│   │   ├── ScriptSandbox.java (NEW - security layer)
│   │   ├── ScriptAPI.java (NEW - exposed API to Lua)
│   │   ├── ScriptTimeout.java (NEW - execution time limiter)
│   │   └── PatternScriptLoader.java (NEW - loads .lua files)
│   └── json/
│       └── JsonPattern.java (existing - unchanged)
└── utils/
    └── noise/
        ├── NoiseAPI.java (NEW - noise functions)
        ├── PerlinNoise.java (NEW)
        ├── SimplexNoise.java (NEW)
        └── VoronoiNoise.java (NEW)

config/betterbuilderswands/patterns/
├── examples/
│   ├── checkerboard.lua
│   ├── natural_stone.lua
│   ├── ripples.lua
│   ├── bricks.lua
│   └── README.txt
└── (user patterns go here)
```

---

## Dependencies

### LuaJ
- **Artifact:** `org.luaj:luaj-jse:3.0.1`
- **Size:** ~300KB
- **License:** MIT (compatible with mod)
- **Reason:** Fast, sandboxable, JIT-capable Lua for JVM

Add to `build.gradle`:
```groovy
dependencies {
    compile 'org.luaj:luaj-jse:3.0.1'
}
```

---

## Implementation Phases

### Phase 1: Core Infrastructure (Week 1)
1. Add LuaJ dependency
2. Implement ScriptEngine wrapper
3. Implement basic ScriptSandbox
4. Create ScriptedPattern (IPlacementPattern impl)
5. Implement PatternScriptLoader
6. Basic integration test

### Phase 2: API & Features (Week 2)
1. Implement NoiseAPI (Perlin, Simplex)
2. Implement ScriptAPI (util functions)
3. Add timeout enforcement (ScriptTimeout)
4. Memory limiting
5. Error handling & reporting

### Phase 3: Polish & Testing (Week 3)
1. Example patterns
2. Extended noise functions (Voronoi, Worley)
3. Performance optimization & caching
4. Comprehensive error messages
5. Documentation
6. User testing

### Phase 4: Advanced (Optional - Week 4)
1. Pattern debugger
2. Live reload
3. Pattern metadata (author, description)
4. Pattern sharing format

---

## Key Design Decisions

### 1. Lua Over JavaScript
- **Reason:** LuaJ is faster, smaller, easier to sandbox
- **Trade-off:** Users must learn Lua (but it's simpler than JS)

### 2. Client-Side Only
- **Reason:** Same as v2.0.0 - server just receives block placements
- **Benefit:** No server-side changes needed

### 3. Dual Pattern System
- **Keep JSON patterns** for beginners
- **Add Lua patterns** for advanced users
- **Same registry** - transparent to rest of system

### 4. Strict Sandboxing
- **Whitelist approach:** Only expose safe APIs
- **Hard limits:** Timeout, memory, iterations
- **Fail gracefully:** Don't crash client

---

## Performance Targets

| Metric | Target | Acceptable | Unacceptable |
|--------|--------|------------|--------------|
| Script compilation | <50ms | <200ms | >500ms |
| Per-block execution | <0.1ms | <1ms | >5ms |
| 1000 block pattern | <100ms | <1000ms | >5000ms |
| Memory overhead | <5MB | <10MB | >20MB |

---

## Security Principles

1. **Principle of Least Privilege:** Only expose what's needed
2. **Defense in Depth:** Multiple layers of protection
3. **Fail Secure:** Errors don't bypass security
4. **Timeout Everything:** No infinite loops
5. **Immutable Inputs:** Scripts can't modify world state

---

## Testing Strategy

### Unit Tests
- ScriptSandbox security tests
- NoiseAPI correctness tests
- ScriptTimeout enforcement tests
- Pattern compilation tests

### Integration Tests
- Full pattern execution flow
- Error handling scenarios
- Performance benchmarks
- Memory leak detection

### User Acceptance Tests
- Example patterns work correctly
- Error messages are clear
- Performance is acceptable
- No client crashes

---

## Success Criteria

✅ **Must Have:**
1. Lua patterns work alongside JSON patterns
2. Sandbox prevents malicious code
3. Timeout prevents hangs
4. Clear error messages
5. At least 5 working example patterns
6. Documentation for pattern authors

✅ **Should Have:**
1. Performance within targets
2. Memory usage within limits
3. JIT compilation working
4. Pattern caching

✅ **Nice to Have:**
1. Live script reloading
2. Pattern debugger
3. Advanced noise functions
4. Pattern metadata

---

## Risk Register

| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| LuaJ conflicts with other mods | HIGH | LOW | Test with common mods, use shading if needed |
| Performance unacceptable | MEDIUM | MEDIUM | Implement caching, optimize hot paths |
| Sandbox bypass found | HIGH | LOW | Code review, security testing, quick patch |
| Users find it too complex | MEDIUM | MEDIUM | Keep JSON patterns, provide examples |
| Memory leaks | MEDIUM | LOW | Proper cleanup, leak detection tests |

---

## Next Steps

See individual implementation documents:
- `02_SCRIPT_ENGINE.md` - LuaJ integration details
- `03_SANDBOX.md` - Security implementation
- `04_API_DESIGN.md` - Exposed Lua API
- `05_NOISE_FUNCTIONS.md` - Noise generation
- `06_PATTERN_LOADER.md` - File loading & compilation
- `07_ERROR_HANDLING.md` - Error reporting
- `08_TESTING_PLAN.md` - Comprehensive test strategy
