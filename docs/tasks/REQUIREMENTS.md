# Requirements Tracking & Change Management

## Purpose

This document tracks requirement changes, deviations, and design decisions for the Scripted Pattern System.

Use this to:
- Document requirement changes
- Track impact of changes
- Justify design decisions
- Communicate blockers

---

## How to Use This Document

### Adding a Requirement Change

1. Copy the template below
2. Fill in all sections
3. Add to the "Changes" section
4. Update affected task files
5. Notify team

### Template

```markdown
### REQ-XXX: Brief Description
**Date:** YYYY-MM-DD
**Proposed By:** Name
**Status:** Proposed / Accepted / Rejected / Implemented
**Priority:** High / Medium / Low
**Affects Tasks:** TASK-XX, TASK-YY

**Current Requirement:**
What we currently plan to do

**Proposed Change:**
What should change and why

**Rationale:**
Why this change is needed

**Impact:**
- Which tasks are affected
- Estimated effort change
- Risk assessment

**Decision:**
Final decision and reasoning

**Implementation Notes:**
How to implement if accepted
```

---

## Current Requirements

### Core Requirements (Must Have)

| ID | Requirement | Status | Source |
|----|-------------|--------|--------|
| REQ-001 | Lua-based scripting engine | ✅ Defined | SCRIPTED_PATTERN_SPEC.md |
| REQ-002 | LuaJ 3.0.1 as implementation | ✅ Defined | Design Decision |
| REQ-003 | Sandbox prevents file I/O | ✅ Defined | Security Model |
| REQ-004 | Sandbox prevents OS access | ✅ Defined | Security Model |
| REQ-005 | Timeout enforcement (5ms) | ✅ Defined | Security Model |
| REQ-006 | Pattern function signature | ✅ Defined | API Design |
| REQ-007 | Perlin noise support | ✅ Defined | API Design |
| REQ-008 | Simplex noise support | ✅ Defined | API Design |
| REQ-009 | Voronoi noise support | ✅ Defined | API Design |
| REQ-010 | Utility functions (hash, distance, etc.) | ✅ Defined | API Design |
| REQ-011 | Palette API (size, weight, pick) | ✅ Defined | API Design |
| REQ-012 | Pattern loading from .lua files | ✅ Defined | Pattern Loader |
| REQ-013 | Pattern caching | ✅ Defined | Pattern Loader |
| REQ-014 | User-friendly error messages | ✅ Defined | Error Handling |
| REQ-015 | 5+ example patterns | ✅ Defined | Examples |
| REQ-016 | Client-side only (no server changes) | ✅ Defined | Architecture |
| REQ-017 | Backwards compatible with JSON patterns | ✅ Defined | Architecture |
| REQ-018 | Performance: <0.1ms per block | ✅ Defined | Performance |
| REQ-019 | Test coverage: 85% | ✅ Defined | Quality |
| REQ-020 | Documentation for pattern authors | ✅ Defined | Documentation |

### Optional Requirements (Nice to Have)

| ID | Requirement | Status | Priority |
|----|-------------|--------|----------|
| REQ-101 | Hot reload (file watching) | 📋 Proposed | Low |
| REQ-102 | Pattern debugger | 📋 Proposed | Low |
| REQ-103 | JavaScript support (Nashorn) | 📋 Proposed | Low |
| REQ-104 | Pattern metadata (author, description) | 📋 Proposed | Medium |
| REQ-105 | In-game pattern tester GUI | 📋 Proposed | Low |
| REQ-106 | 3D noise visualization | 📋 Proposed | Low |

---

## Requirement Changes

### REQ-CHANGE-001: Increase Timeout from 5ms to 10ms
**Date:** _(example - no changes yet)_
**Proposed By:** _(developer name)_
**Status:** ⏳ Proposed
**Priority:** Medium
**Affects Tasks:** TASK-07

**Current Requirement:**
Scripts timeout after 5ms execution time

**Proposed Change:**
Increase timeout to 10ms

**Rationale:**
Complex patterns with multiple noise layers may need more time.
FBM with 4 octaves + multiple noise calls can exceed 5ms on slower systems.

**Impact:**
- TASK-07: Update MAX_TIME_MS constant
- Testing: Update timeout tests
- Risk: Slightly longer hang potential, but still acceptable
- Effort: 5 minutes to change constant

**Decision:**
_(To be decided by team)_

**Implementation Notes:**
```java
// In InstructionCounter.java
private static final long MAX_TIME_MS = 10; // Changed from 5
```

---

### REQ-CHANGE-002: Add More Noise Functions
**Date:** _(example)_
**Proposed By:** _(developer name)_
**Status:** 📋 Proposed
**Priority:** Low
**Affects Tasks:** TASK-02, TASK-08

**Current Requirement:**
Support Perlin, Simplex, Voronoi noise

**Proposed Change:**
Add curl noise and domain warping

**Rationale:**
Advanced users requested more noise varieties for complex effects

**Impact:**
- TASK-02: +1 day effort to implement
- TASK-08: Minor binding changes
- Risk: Scope creep
- Effort: ~1 day

**Decision:**
_(Defer to Phase 4 / post-MVP)_

---

## Design Decisions

### DD-001: LuaJ Over Nashorn
**Date:** 2026-08-06
**Decided By:** Planning Phase
**Status:** ✅ Final

**Options Considered:**
1. LuaJ (Lua)
2. Nashorn (JavaScript)
3. GraalVM (JavaScript)
4. Custom DSL

**Decision:** LuaJ

**Rationale:**
- Faster than Nashorn
- Smaller than GraalVM
- Easier to sandbox
- Already used in Minecraft mods
- Simple syntax

**Trade-offs:**
- Users must learn Lua (not JavaScript)
- But Lua is simpler than JS

---

### DD-002: Client-Side Only
**Date:** 2026-08-06
**Decided By:** Planning Phase
**Status:** ✅ Final

**Decision:** Patterns execute on client only

**Rationale:**
- Same as existing JSON pattern system
- No server-side changes needed
- Server just receives final block placements
- Simpler implementation

**Trade-offs:**
- Client must have pattern scripts
- But this is consistent with current system

---

### DD-003: Timeout Value (5ms)
**Date:** 2026-08-06
**Decided By:** Planning Phase
**Status:** ✅ Final

**Decision:** 5ms timeout per pattern function call

**Rationale:**
- Prevents infinite loops
- Allows complex patterns
- Fast enough to not be noticeable
- Can be increased if needed

**Trade-offs:**
- Very complex patterns might timeout
- But users can simplify or reduce octaves

---

## Blockers & Issues

### Current Blockers

_(None yet - update as issues arise)_

### Resolved Blockers

_(Track resolved issues for reference)_

---

## Interface Contracts

### Pattern Function Signature (LOCKED)

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return 0  -- or nil
end
```

**Status:** 🔒 LOCKED - Do not change without team discussion

**Rationale:** This is the core interface. Changing it breaks all patterns.

---

### Noise API (STABLE)

```java
noise.perlin(x, z) -> double [-1, 1]
noise.simplex(x, z) -> double [-1, 1]
noise.voronoi(x, z) -> int (cell ID)
noise.fbm(x, z, octaves) -> double [-1, 1]
```

**Status:** ✅ STABLE - Can extend but don't break existing methods

---

### Palette API (STABLE)

```java
palette.size() -> int
palette.getWeight(index) -> int
palette.pickWeighted() -> int
```

**Status:** ✅ STABLE - Can extend but don't break existing methods

---

## Performance Requirements

| Metric | Target | Measured | Status |
|--------|--------|----------|--------|
| Script compilation | <50ms | TBD | ⏳ |
| Per-block execution | <0.1ms | TBD | ⏳ |
| 1000 block pattern | <100ms | TBD | ⏳ |
| Perlin noise call | <100ns | TBD | ⏳ |
| Memory per engine | <5MB | TBD | ⏳ |

**Update these as benchmarks are completed**

---

## Security Requirements Checklist

- [ ] File I/O blocked (io library)
- [ ] OS access blocked (os library)
- [ ] Network blocked (no sockets)
- [ ] Reflection blocked (debug library)
- [ ] Require blocked (package loading)
- [ ] Timeout enforced (<5ms)
- [ ] Memory limited
- [ ] All security tests pass
- [ ] Penetration testing attempted

---

## Quality Metrics

| Metric | Target | Current | Status |
|--------|--------|---------|--------|
| Code Coverage | 85% | 0% | ⏳ |
| Unit Tests | 200+ | 0 | ⏳ |
| Integration Tests | 30+ | 0 | ⏳ |
| Security Tests | 20+ | 0 | ⏳ |
| Documentation | 100% | 0% | ⏳ |

---

## Communication Protocol

### When to Update This Document

1. **Before changing requirements:**
   - Add proposed change
   - Discuss with team
   - Update status to Accepted/Rejected
   - Update affected tasks

2. **When discovering blockers:**
   - Document immediately
   - Notify team
   - Propose workarounds

3. **When making design decisions:**
   - Document rationale
   - List alternatives considered
   - Explain trade-offs

### Notification Process

1. Major changes: Email/Slack team
2. Minor changes: Update document, note in standup
3. Blockers: Immediate notification

---

## Version History

| Date | Version | Changes | Author |
|------|---------|---------|--------|
| 2026-08-06 | 1.0 | Initial requirements | - |

---

**Last Updated:** 2026-08-06
**Next Review:** Weekly or as needed
**Document Owner:** Project Lead
