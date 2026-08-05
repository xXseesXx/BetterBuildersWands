# TASK-04: Palette API Implementation

## Status
- [x] Not Started | [ ] In Progress | [ ] Complete | [ ] Blocked

## Assignment
**Assigned To:** Unassigned | **Estimated:** 4 hours | **Actual:** ___

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/04_API_DESIGN.md` (section: Palette API)
     - API methods specification
     - Weighted random selection algorithm
     - Immutability requirements
     - Usage examples

**Estimated Reading Time:** 10 minutes

---

## Dependencies
**Input:** Palette entry structure | **Output:** PaletteAPI.java + tests | **Depends On:** None

## Description
Implement API for accessing wand palette from Lua scripts. Provides read-only access to block types and weighted random selection.

## Requirements
- `size()` - Return number of palette slots
- `getWeight(index)` - Return stack size (weight) of slot
- `pickWeighted()` - Weighted random selection based on stack sizes
- Read-only (no modification allowed)
- Deterministic random (based on pattern seed)

## Implementation
**File:** `src/main/java/portablejim/bbw/patterns/scripted/api/PaletteAPI.java`

```java
public class PaletteAPI {
    private final List<PaletteEntry> entries;
    private final Random random;
    
    public PaletteAPI(List<PaletteEntry> entries, long seed) {
        this.entries = Collections.unmodifiableList(entries);
        this.random = new Random(seed);
    }
    
    public int size() {
        return entries.size();
    }
    
    public int getWeight(int index) {
        if (index < 0 || index >= entries.size()) return 0;
        return entries.get(index).stackSize;
    }
    
    public int pickWeighted() {
        int totalWeight = entries.stream()
            .mapToInt(e -> e.stackSize).sum();
        int rand = random.nextInt(totalWeight);
        int cumulative = 0;
        
        for (int i = 0; i < entries.size(); i++) {
            cumulative += entries.get(i).stackSize;
            if (rand < cumulative) return i;
        }
        return 0;
    }
}
```

## Acceptance Criteria
- [ ] size() returns correct count
- [ ] getWeight() returns stack sizes
- [ ] getWeight() handles invalid indices
- [ ] pickWeighted() respects weights
- [ ] pickWeighted() is deterministic with seed
- [ ] List is immutable (no setters)
- [ ] Unit tests pass

## Testing
```java
@Test
public void testSize() {
    PaletteAPI palette = createPalette(3);
    assertEquals(3, palette.size());
}

@Test
public void testWeightedSelection() {
    // Entry 0: weight 80, Entry 1: weight 20
    PaletteAPI palette = createWeightedPalette(80, 20);
    
    int[] counts = new int[2];
    for (int i = 0; i < 1000; i++) {
        counts[palette.pickWeighted()]++;
    }
    
    // Should be ~80% entry 0, ~20% entry 1
    assertTrue(counts[0] > 700 && counts[0] < 900);
}
```

**Reference:** docs/implementation/04_API_DESIGN.md
**Priority:** MEDIUM | **Last Modified:** 2026-08-06
