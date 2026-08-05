# Lua-Based Scripted Patterns - Implementation Roadmap

## Executive Summary

This document provides a complete implementation plan for adding Lua-based scripted patterns to Better Builder's Wands for Minecraft 1.7.10. The system will allow users to write custom block placement patterns using Lua scripts, providing Shadertoy-style creative freedom while maintaining security and performance.

**Status:** ✅ Planning Complete - Ready for Implementation

---

## Quick Links

1. [Overview & Architecture](01_OVERVIEW.md)
2. [Script Engine Implementation](02_SCRIPT_ENGINE.md)
3. [Sandbox Security](03_SANDBOX.md)
4. [API Design](04_API_DESIGN.md)
5. [Noise Functions](05_NOISE_FUNCTIONS.md)
6. [Pattern Loader](06_PATTERN_LOADER.md)
7. [Error Handling](07_ERROR_HANDLING.md)
8. [Testing Plan](08_TESTING_PLAN.md)

---

## Implementation Phases

### Phase 1: Foundation (Week 1) - 5 days

**Goal:** Get basic Lua execution working with sandbox

#### Day 1-2: Dependencies & Core Setup
- [ ] Add LuaJ dependency to build.gradle
- [ ] Create package structure
- [ ] Setup basic ScriptEngine wrapper
- [ ] Write initial unit tests

#### Day 3-4: Sandbox Implementation
- [ ] Implement ScriptSandbox
- [ ] Implement InstructionCounter for timeout
- [ ] Remove dangerous Lua libraries
- [ ] Write security tests

#### Day 5: Integration
- [ ] Create ScriptedPattern (IPlacementPattern impl)
- [ ] Test end-to-end basic script execution
- [ ] Verify sandbox restrictions work

**Deliverables:**
- ✅ LuaJ integrated
- ✅ Basic script execution works
- ✅ Sandbox prevents file I/O, OS access
- ✅ Timeout enforcement working
- ✅ Unit tests passing

---

### Phase 2: API & Features (Week 2) - 5 days

**Goal:** Add noise functions and full API

#### Day 1-2: Noise Implementation
- [ ] Implement PerlinNoise
- [ ] Implement SimplexNoise
- [ ] Implement VoronoiNoise
- [ ] Write noise correctness tests
- [ ] Benchmark performance

#### Day 3: API Design
- [ ] Implement NoiseAPI
- [ ] Implement UtilAPI
- [ ] Implement PaletteAPI
- [ ] Bind APIs to Lua globals
- [ ] Write API tests

#### Day 4: Pattern Loader
- [ ] Implement PatternScriptLoader
- [ ] Implement file discovery
- [ ] Implement ScriptCache
- [ ] Integrate with pattern registry

#### Day 5: Advanced Features
- [ ] Implement FBM, ridged, turbulence
- [ ] Add script validation
- [ ] Optimize hot paths
- [ ] Performance benchmarks

**Deliverables:**
- ✅ All noise functions working
- ✅ Full Lua API exposed
- ✅ Patterns load from files
- ✅ Caching working
- ✅ Performance within targets

---

### Phase 3: Polish & Testing (Week 3) - 5 days

**Goal:** Production-ready with excellent UX

#### Day 1-2: Error Handling
- [ ] Implement ErrorHandler with user-friendly messages
- [ ] Add ScriptValidator
- [ ] Implement fallback patterns
- [ ] Test all error scenarios

#### Day 3: Example Patterns
- [ ] Write checkerboard.lua
- [ ] Write natural_stone.lua
- [ ] Write ripples.lua
- [ ] Write bricks.lua
- [ ] Write voronoi_cells.lua
- [ ] Write README.txt guide

#### Day 4: Documentation
- [ ] Write user guide
- [ ] Document all API functions
- [ ] Create troubleshooting guide
- [ ] Add inline code comments

#### Day 5: Testing
- [ ] Run full test suite
- [ ] Perform security audit
- [ ] Test with common mods
- [ ] Performance profiling

**Deliverables:**
- ✅ Clear error messages
- ✅ 5+ example patterns
- ✅ Complete documentation
- ✅ All tests pas
- ✅ Ready for alpha release

---

### Phase 4: Advanced Features (Optional - Week 4)

**Goal:** Nice-to-have features

- [ ] Live script reload (file watching)
- [ ] Pattern metadata (author, description)
- [ ] In-game pattern tester GUI
- [ ] Pattern debugger
- [ ] Pattern sharing format (export/import)
- [ ] JavaScript support (Nashorn alternative)

---

## Technical Architecture Summary

```
┌─────────────────────────────────────────────────────┐
│                 Minecraft Client                    │
├─────────────────────────────────────────────────────┤
│                                                     │
│  ItemWand                                           │
│    └─> WandWorker                                   │
│         └─> PatternRegistry                         │
│              ├─> JsonPattern (existing)             │
│              └─> ScriptedPattern (NEW)              │
│                   └─> CompiledScript                │
│                        └─> ScriptEngine             │
│                             ├─> LuaJ                │
│                             ├─> ScriptSandbox       │
│                             ├─> NoiseAPI            │
│                             ├─> PaletteAPI          │
│                             └─> UtilAPI             │
│                                                     │
│  PatternScriptLoader                                │
│    ├─> File Discovery                               │
│    ├─> ScriptCache                                  │
│    └─> Script Compilation                           │
│                                                     │
└─────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────┐
│           config/betterbuilderswands/               │
├─────────────────────────────────────────────────────┤
│                                                     │
│  patterns/                                          │
│    ├─ examples/                                     │
│    │   ├─ checkerboard.lua                          │
│    │   ├─ natural_stone.lua                         │
│    │   ├─ bricks.lua                                │
│    │   └─ README.txt                                │
│    └─ custom/                                       │
│        └─ (user patterns)                           │
│                                                     │
└─────────────────────────────────────────────────────┘
```

---

## Key Design Decisions

### 1. Why Lua? (✅ Decided: LuaJ)

**Alternatives considered:**
- ❌ JavaScript (Nashorn): Slower, deprecated
- ❌ GraalVM JS: Too heavy (large dependency)
- ❌ Custom DSL: Too much work

**Reasons for Lua:**
- ✅ Fast (JIT compilation)
- ✅ Small (~300KB)
- ✅ Easy to sandbox
- ✅ Simple syntax
- ✅ Already used in Minecraft mods (ComputerCraft)

### 2. Client-Side Only (✅ Decided)

**Why:**
- Same as existing v2.0.0 pattern system
- No server-side changes needed
- Server just receives final block placements
- Simpler implementation

### 3. Dual Pattern System (✅ Decided)

**Keep JSON patterns** for beginners
**Add Lua patterns** for advanced users
**Same registry** - transparent to rest of system

### 4. Strict Sandboxing (✅ Decided)

**Whitelist approach:**
- Only expose what's needed
- Remove io, os, require, debug libraries
- Timeout enforcement
- Memory limits

---

## Performance Targets

| Metric | Target | Acceptable | Unacceptable |
|--------|--------|------------|--------------|
| Script compilation | <50ms | <200ms | >500ms |
| Per-block execution | <0.1ms | <1ms | >5ms |
| 1000 block pattern | <100ms | <1000ms | >5000ms |
| Memory overhead | <5MB | <10MB | >20MB |
| Perlin noise call | <100ns | <500ns | >1000ns |

---

## Security Checklist

Before release, verify:

- [ ] File I/O blocked (io library removed)
- [ ] OS access blocked (os library removed)
- [ ] Network access blocked (no socket library)
- [ ] Java class loading blocked (luajava removed)
- [ ] Reflection blocked (debug library removed)
- [ ] Timeout enforcement working
- [ ] Memory limits enforced
- [ ] Global state immutable
- [ ] Input objects read-only
- [ ] Error messages don't leak system info
- [ ] All security tests passing
- [ ] Code review completed
- [ ] Penetration testing attempted

---

## Testing Strategy

### Test Pyramid

- **80% Unit Tests** (~200 tests)
  - Script engine
  - Sandbox security
  - Noise functions
  - Pattern loader
  - Error handling

- **15% Integration Tests** (~30 tests)
  - Full pattern execution
  - API integration
  - Performance benchmarks
  - Cache behavior

- **5% E2E Tests** (~10 tests)
  - In-game wand usage
  - Pattern selection
  - Error display
  - Hot reload

**Target Coverage:** 85%
**Test Execution Time:** <5 minutes

---

## Dependencies

### New Dependencies

```groovy
dependencies {
    compile 'org.luaj:luaj-jse:3.0.1'  // ~300KB
}
```

### Dependency Tree

```
betterbuilderswands
└── luaj-jse:3.0.1
    └── (no transitive dependencies)
```

**Total size impact:** ~300KB

---

## Compatibility

### Minecraft Version
- ✅ 1.7.10 (target)
- ⚠️ Other versions: Untested but likely compatible

### Mod Compatibility
- ✅ Forge mods (standard)
- ⚠️ ComputerCraft: Both use LuaJ (should coexist)
- ⚠️ OpenComputers: Different Lua impl (should be fine)

### Java Version
- ✅ Java 8 (Minecraft 1.7.10 requires Java 7+)
- ✅ Java 11+ (LuaJ compatible)

---

## Risk Management

| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| LuaJ conflicts with other mods | HIGH | LOW | Test with common mods, use shading if needed |
| Performance unacceptable | MEDIUM | MEDIUM | Implement caching, optimize hot paths |
| Sandbox bypass found | HIGH | LOW | Code review, security testing, quick patch |
| Users find it too complex | MEDIUM | MEDIUM | Keep JSON patterns, provide examples |
| Memory leaks | MEDIUM | LOW | Proper cleanup, leak detection tests |

---

## Success Criteria

### Must Have (MVP)
- [ ] Lua patterns work alongside JSON patterns
- [ ] Sandbox prevents malicious code
- [ ] Timeout prevents hangs
- [ ] Clear error messages
- [ ] At least 5 working example patterns
- [ ] Documentation for pattern authors
- [ ] All tests passing
- [ ] No crashes or major bugs

### Should Have
- [ ] Performance within targets
- [ ] Memory usage within limits
- [ ] JIT compilation working
- [ ] Pattern caching effective
- [ ] Hot reload working

### Nice to Have
- [ ] Pattern debugger
- [ ] Live script editing
- [ ] Advanced noise functions
- [ ] Pattern metadata
- [ ] Pattern sharing

---

## Release Plan

### Alpha Release (End of Week 3)
- Internal testing
- Limited user group
- Gather feedback

### Beta Release (Week 4)
- Public testing
- Bug fixes
- Performance optimization

### Stable Release (Week 5+)
- Full documentation
- Example patterns
- Community patterns

---

## Maintenance Plan

### Ongoing
- Bug fixes
- Security patches
- Performance optimization
- Example patterns

### Monthly
- Review user feedback
- Add requested features
- Update documentation

### Estimated Maintenance: <1 day/month

---

## Getting Started with Implementation

### Step 1: Setup
```bash
cd BetterBuildersWands
git checkout -b feature/scripted-patterns
```

### Step 2: Add Dependency
Edit `build.gradle`:
```groovy
dependencies {
    compile 'org.luaj:luaj-jse:3.0.1'
}
```

### Step 3: Create Package Structure
```bash
mkdir -p src/main/java/portablejim/bbw/patterns/scripted
mkdir -p src/main/java/portablejim/bbw/patterns/scripted/api
mkdir -p src/main/java/portablejim/bbw/utils/noise
mkdir -p src/test/java/portablejim/bbw/patterns/scripted
```

### Step 4: Start with ScriptEngine
See [02_SCRIPT_ENGINE.md](02_SCRIPT_ENGINE.md) for implementation details.

### Step 5: Follow Phase 1 Checklist
Work through each item systematically, testing as you go.

---

## Questions?

If you have questions during implementation:

1. **Architecture questions:** See [01_OVERVIEW.md](01_OVERVIEW.md)
2. **Security questions:** See [03_SANDBOX.md](03_SANDBOX.md)
3. **API questions:** See [04_API_DESIGN.md](04_API_DESIGN.md)
4. **Testing questions:** See [08_TESTING_PLAN.md](08_TESTING_PLAN.md)

---

## Conclusion

This implementation plan provides a complete blueprint for adding Lua-based scripted patterns to Better Builder's Wands. The phased approach allows for incremental development with clear deliverables at each stage.

**Estimated Total Time:** 3-4 weeks for full implementation

**Key Success Factors:**
1. Strong sandboxing (security first)
2. Excellent error messages (UX first)
3. Good performance (benchmarking)
4. Comprehensive testing (quality)
5. Clear documentation (adoption)

**Next Step:** Begin Phase 1, Day 1 - Add LuaJ dependency and create core structure.

---

**Good luck with implementation! 🚀**
