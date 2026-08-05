# TASK-03: Utility API Implementation

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 4 hours | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/04_API_DESIGN.md` (section: Utility API)
     - Complete utility function specifications
     - Usage examples
     - Expected behavior

**Estimated Reading Time:** 10 minutes

---

## Dependencies
**Input:** Math utility specs | **Output:** UtilAPI.java + tests | **Depends On:** None

## Description
Implement utility functions for Lua scripts: hash, distance, map, clamp.

## Requirements
- `hash(x, z)` - Deterministic hash for pseudorandom
- `hash3d(x, y, z)` - 3D hash
- `distance(x1, y1, x2, y2)` - Euclidean distance
- `manhattan(x1, y1, x2, y2)` - Manhattan distance
- `map(value, inMin, inMax, outMin, outMax)` - Range mapping
- `clamp(value, min, max)` - Value clamping

## Implementation
**File:** `src/main/java/portablejim/bbw/patterns/scripted/api/UtilAPI.java`

```java
public class UtilAPI {
    public int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }
    
    public double distance(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1, dy = y2 - y1;
        return Math.sqrt(dx*dx + dy*dy);
    }
    
    public double map(double value, double inMin, double inMax, 
                      double outMin, double outMax) {
        return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
    }
    
    public double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
```

## Acceptance Criteria
- [ ] All 6 functions implemented
- [ ] Hash is deterministic
- [ ] Distance calculations correct
- [ ] Map handles edge cases
- [ ] Unit tests pass
- [ ] JavaDoc complete

## Testing
```java
@Test
public void testHashDeterminism() {
    UtilAPI util = new UtilAPI();
    assertEquals(util.hash(10, 20), util.hash(10, 20));
}

@Test
public void testDistance() {
    UtilAPI util = new UtilAPI();
    assertEquals(5.0, util.distance(0, 0, 3, 4), 0.001);
}
```

**Reference:** docs/implementation/04_API_DESIGN.md
**Priority:** MEDIUM | **Last Modified:** 2026-08-06
