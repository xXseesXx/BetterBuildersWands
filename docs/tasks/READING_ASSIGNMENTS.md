# Reading Assignments - Quick Reference

This document provides a quick lookup of what to read before starting each task.

---

## Reading Time Summary

| Task | Estimated Reading | Priority |
|------|------------------|----------|
| TASK-01 | 15 min | HIGH |
| TASK-02 | 45 min | HIGH |
| TASK-03 | 10 min | MEDIUM |
| TASK-04 | 10 min | MEDIUM |
| TASK-05 | 30 min | MEDIUM |
| TASK-06 | 60 min | CRITICAL |
| TASK-07 | 45 min | CRITICAL |
| TASK-08 | 30 min | HIGH |
| TASK-09 | 30 min | HIGH |
| TASK-10 | 40 min | HIGH |
| TASK-11 | 30 min | MEDIUM |
| TASK-12 | 60 min | HIGH |

**Total Reading Time:** ~6-7 hours (one-time investment)

---

## TASK-01: Project Setup & Dependencies

### Must Read
- `docs/implementation/01_OVERVIEW.md` (sections: Project Structure, Dependencies)

### Recommended
- `SCRIPTED_PATTERN_SPEC.md` (section: 1.1 Technical Viability)
- `docs/implementation/00_IMPLEMENTATION_ROADMAP.md` (section: Dependencies)

**Time:** 15 minutes

---

## TASK-02: Noise Functions Implementation

### Must Read
- `docs/implementation/05_NOISE_FUNCTIONS.md` (complete file)
  - Perlin, Simplex, Voronoi algorithms
  - Performance strategies
  - Testing approach

### Recommended
- External: Perlin noise reference (http://adrianb.io/2014/08/09/perlinnoise.html)
- External: Simplex noise paper (https://weber.itn.liu.se/~stegu/simplexnoise/simplexnoise.pdf)
- `docs/implementation/04_API_DESIGN.md` (section: Noise API)

**Time:** 45 minutes

---

## TASK-03: Utility API Implementation

### Must Read
- `docs/implementation/04_API_DESIGN.md` (section: Utility API)

**Time:** 10 minutes

---

## TASK-04: Palette API Implementation

### Must Read
- `docs/implementation/04_API_DESIGN.md` (section: Palette API)
  - API methods
  - Weighted random algorithm
  - Immutability requirements

**Time:** 10 minutes

---

## TASK-05: Example Pattern Scripts

### Must Read
- `docs/implementation/04_API_DESIGN.md` (complete file)
  - Pattern function signature
  - All API functions
  - Example patterns section

### Recommended
- `SCRIPTED_PATTERN_SPEC.md` (section: 5. EXAMPLE PATTERNS)
- Basic Lua syntax (if unfamiliar)

**Time:** 30 minutes

---

## TASK-06: Script Engine Core

### Must Read
- `docs/implementation/02_SCRIPT_ENGINE.md` (complete file)
  - LuaJ integration
  - Compilation/execution
  - Thread safety
  - Engine pooling

### Recommended
- LuaJ docs: http://www.luaj.org/luaj/3.0/README.html
- `docs/implementation/04_API_DESIGN.md` (section: Pattern Function Signature)
- `docs/implementation/01_OVERVIEW.md` (section: Architecture)

**Time:** 60 minutes

**Critical Concepts:**
- Lua Globals vs thread-local contexts
- LuaValue type system
- Java-to-Lua coercion
- Engine pooling

---

## TASK-07: Sandbox Security Layer

### Must Read
- `docs/implementation/03_SANDBOX.md` (complete file)
  - Security model
  - Instruction counting
  - Memory limits
  - Security tests

### Critical
- `SCRIPTED_PATTERN_SPEC.md` (section: 4. SECURITY MODEL)

**Time:** 45 minutes

**⚠️ SECURITY CRITICAL** - Read thoroughly!

---

## TASK-08: API Integration & Binding

### Must Read
- `docs/implementation/04_API_DESIGN.md` (sections: NoiseAPI, PaletteAPI, UtilAPI)
- `docs/implementation/02_SCRIPT_ENGINE.md` (section: API Binding)

### Review
- TASK-02, TASK-03, TASK-04 implementations

**Time:** 30 minutes

---

## TASK-09: ScriptedPattern Implementation

### Must Read
- Existing `IPlacementPattern` interface (in codebase)
- `docs/implementation/02_SCRIPT_ENGINE.md` (section: ScriptedPattern Implementation)

### Recommended
- `docs/implementation/07_ERROR_HANDLING.md` (section: Fallback Behavior)
- Existing JSON pattern implementations

**Time:** 30 minutes

---

## TASK-10: Pattern Loader & Registry

### Must Read
- `docs/implementation/06_PATTERN_LOADER.md` (complete file)
  - File discovery
  - Caching
  - Hot reload
  - Registry integration

### Review
- Existing pattern registry (in codebase)

**Time:** 40 minutes

---

## TASK-11: Documentation & User Guide

### Must Read
- `docs/implementation/07_ERROR_HANDLING.md` (section: User Documentation)
- `docs/implementation/04_API_DESIGN.md` (complete file)

### Recommended
- TASK-05 example patterns
- `SCRIPTED_PATTERN_SPEC.md` (section: 7. USER EXPERIENCE)

**Time:** 30 minutes

---

## TASK-12: Testing Infrastructure

### Must Read
- `docs/implementation/08_TESTING_PLAN.md` (complete file)
  - Testing strategy
  - Unit/integration/E2E tests
  - Performance benchmarks
  - Security tests

### Skim
- Testing sections in all implementation docs (01-07)

**Time:** 60 minutes (ongoing)

**Note:** Tests written alongside implementation

---

## Recommended Reading Order for New Contributors

### Phase 1: Overview (30 min)
1. `SCRIPTED_PATTERN_SPEC.md` - Skim for context
2. `docs/implementation/00_IMPLEMENTATION_ROADMAP.md` - Big picture
3. `docs/implementation/01_OVERVIEW.md` - Architecture

### Phase 2: Core Concepts (2 hours)
4. `docs/implementation/02_SCRIPT_ENGINE.md` - Engine fundamentals
5. `docs/implementation/03_SANDBOX.md` - Security model
6. `docs/implementation/04_API_DESIGN.md` - API contracts

### Phase 3: Supporting Systems (1.5 hours)
7. `docs/implementation/05_NOISE_FUNCTIONS.md` - Algorithms
8. `docs/implementation/06_PATTERN_LOADER.md` - File handling
9. `docs/implementation/07_ERROR_HANDLING.md` - UX

### Phase 4: Quality (1 hour)
10. `docs/implementation/08_TESTING_PLAN.md` - Testing

### Phase 5: Start Working!
Choose a task and read its specific requirements.

---

## Common Reading Questions

### "Do I need to read everything before starting?"
**No.** Read the overview docs (Phase 1) first, then read task-specific docs when you start that task.

### "What if I don't understand something?"
**Ask!** Add questions to the task file's Notes section or discuss with team.

### "Can I skip the external resources?"
**For core tasks like TASK-02:** No, they're essential for understanding algorithms.
**For others:** Yes, they're supplementary.

### "How often should I re-read docs?"
- **Before starting task:** Full read
- **During implementation:** Reference as needed
- **When blocked:** Re-read relevant sections

### "Are examples required reading?"
**Yes!** Code examples often clarify what prose descriptions miss.

---

## Reading Tips

### Effective Reading Strategy
1. **Skim first** - Get the structure
2. **Read carefully** - Focus on MUST READ sections
3. **Try examples** - Type them out if helpful
4. **Take notes** - Write down key points
5. **Review before coding** - Quick refresh

### What to Focus On
- ✅ **Interfaces and contracts** - These are locked
- ✅ **Security requirements** - Critical for TASK-07
- ✅ **Performance targets** - Your implementation must meet these
- ✅ **Error cases** - How to handle failures
- ⚠️ **Implementation details** - Understand approach but adapt as needed

### What to Skim
- Implementation code you'll rewrite anyway
- Advanced optimizations (focus on MVP first)
- Optional features
- Extensive examples (read 1-2 thoroughly, skim rest)

---

## Documentation Structure Guide

### Implementation Docs (`docs/implementation/`)
- **00:** Roadmap and overview
- **01:** Architecture and structure
- **02:** Script engine core
- **03:** Security and sandboxing
- **04:** API design and contracts
- **05:** Noise algorithm implementations
- **06:** Pattern loading system
- **07:** Error handling and UX
- **08:** Testing strategy

### Task Docs (`docs/tasks/`)
- **00:** Task overview and tracking
- **TASK-XX:** Individual task specs
- **REQUIREMENTS:** Change management
- **README:** Process guide

---

## Time Investment Analysis

### First-Time Reading
- **All docs:** ~6-7 hours
- **Just task-specific:** ~2-3 hours
- **Bare minimum:** ~1 hour (overview + your task)

### Return on Investment
- Fewer questions during implementation
- Fewer bugs and rework
- Better architectural decisions
- Faster code reviews
- More maintainable code

**Recommendation:** Invest 3-4 hours in overview + task reading. You'll save 10+ hours in rework.

---

## Quick Lookup: "I need to know about..."

| Topic | Read This |
|-------|-----------|
| Why Lua? | 01_OVERVIEW.md, SCRIPTED_PATTERN_SPEC.md sec 1.1 |
| Security | 03_SANDBOX.md (complete) |
| API functions | 04_API_DESIGN.md (complete) |
| Noise algorithms | 05_NOISE_FUNCTIONS.md (complete) |
| Error messages | 07_ERROR_HANDLING.md |
| Testing approach | 08_TESTING_PLAN.md |
| LuaJ usage | 02_SCRIPT_ENGINE.md, LuaJ docs |
| Pattern format | 04_API_DESIGN.md (Pattern Function Signature) |
| Performance targets | All docs have performance sections |
| Thread safety | 02_SCRIPT_ENGINE.md (Engine Pool) |

---

**Last Updated:** 2026-08-06
**Maintained By:** Documentation team
