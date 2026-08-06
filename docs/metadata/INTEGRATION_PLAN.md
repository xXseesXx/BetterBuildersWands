# Integration Plan: Connect PatternRegistry to ItemPatternWand

**Goal:** Make Lua and JSON patterns from PatternRegistry visible and selectable in-game

**Status:** READY FOR IMPLEMENTATION  
**Priority:** HIGH  
**Estimated Time:** 2-4 hours

---

## Overview

Connect the existing (but unused) PatternRegistry to ItemPatternWand so that patterns loaded from files become visible in the pattern cycling UI.

---

## Implementation Steps

### Phase 1: Registry Initialization (BetterBuildersWandsMod.java)

**File:** `src/main/java/portablejim/bbw/BetterBuildersWandsMod.java`

#### Step 1.1: Add Registry Field
```java
import portablejim.bbw.core.pattern.PatternRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BetterBuildersWandsMod {
    // ... existing fields ...
    
    @SideOnly(Side.CLIENT)
    public static PatternRegistry patternRegistry;
```

**Rationale:** Client-side only because patterns are calculated client-side (CLIENT_AUTHORITATIVE model).

#### Step 1.2: Initialize in preInit
```java
@EventHandler
public void preInit(FMLPreInitializationEvent event) {
    logger = event.getModLog();
    
    // Initialize pattern registry (client-side only)
    if (event.getSide().isClient()) {
        patternRegistry = new PatternRegistry();
        patternRegistry.loadPatterns();
        logger.info("Pattern registry initialized with " + 
                    patternRegistry.getPatternIds().length + " patterns");
    }
    
    // ... rest of preInit ...
}
```

**Rationale:** Load patterns early so they're available when ItemPatternWand is constructed.

---

### Phase 2: ItemPatternWand Integration (ItemPatternWand.java)

**File:** `src/main/java/portablejim/bbw/core/items/ItemPatternWand.java`

#### Step 2.1: Remove/Modify Local Pattern Storage

**Current:**
```java
private final Map<String, PatternWithPalette> patterns = new HashMap<>();
```

**Option A (Hybrid - Recommended):**
Keep for hardcoded fallbacks, add registry lookup:
```java
private final Map<String, PatternWithPalette> hardcodedPatterns = new HashMap<>();

private IPlacementPattern getPatternFromRegistry(String id) {
    if (BetterBuildersWandsMod.patternRegistry != null) {
        return BetterBuildersWandsMod.patternRegistry.getPattern(id);
    }
    return null;
}

private String[] getAllPatternIds() {
    if (BetterBuildersWandsMod.patternRegistry != null) {
        return BetterBuildersWandsMod.patternRegistry.getPatternIds();
    }
    // Fallback to hardcoded
    return hardcodedPatterns.keySet().toArray(new String[0]);
}
```

**Option B (Full Replacement):**
Remove local storage entirely, use only registry.

**Recommendation:** Use Option A for safety—keeps existing patterns working even if registry fails to load.

#### Step 2.2: Modify getPattern() Method

**Current:**
```java
@Override
public IPlacementPattern getPattern(ItemStack wand) {
    String patternId = getPatternId(wand);
    PatternWithPalette pwp = patterns.get(patternId);
    return pwp != null ? pwp.pattern : patterns.get(defaultPatternId).pattern;
}
```

**New:**
```java
@Override
public IPlacementPattern getPattern(ItemStack wand) {
    String patternId = getPatternId(wand);
    
    // Try registry first
    IPlacementPattern pattern = getPatternFromRegistry(patternId);
    if (pattern != null) {
        return pattern;
    }
    
    // Fallback to hardcoded patterns
    PatternWithPalette pwp = hardcodedPatterns.get(patternId);
    if (pwp != null) {
        return pwp.pattern;
    }
    
    // Ultimate fallback to default
    pwp = hardcodedPatterns.get(defaultPatternId);
    return pwp != null ? pwp.pattern : null;
}
```

#### Step 2.3: Modify cyclePattern() Method

**Current:**
```java
@Override
public void cyclePattern(ItemStack wand, boolean forward) {
    String currentId = getPatternId(wand);
    String[] patternIds = patterns.keySet().toArray(new String[0]);
    // ... cycling logic ...
}
```

**New:**
```java
@Override
public void cyclePattern(ItemStack wand, boolean forward) {
    String currentId = getPatternId(wand);
    String[] patternIds = getAllPatternIds();  // ← Uses registry + hardcoded
    
    // Rest of cycling logic stays the same
    int currentIndex = 0;
    for (int i = 0; i < patternIds.length; i++) {
        if (patternIds[i].equals(currentId)) {
            currentIndex = i;
            break;
        }
    }
    
    int nextIndex = forward 
        ? (currentIndex + 1) % patternIds.length
        : (currentIndex - 1 + patternIds.length) % patternIds.length;
    
    String nextId = patternIds[nextIndex];
    
    // Save to NBT (unchanged)
    // ...
}
```

#### Step 2.4: Update Tooltip Display

**Current:**
```java
lines.add("§bPattern: §f" + pattern.getName());
```

**Enhancement (Optional):**
```java
String patternName = pattern.getName();
// Strip "lua:" prefix for cleaner display
if (patternId.startsWith("lua:")) {
    lines.add("§bPattern: §f" + patternName + " §7(Lua)");
} else if (patternId.startsWith("json:")) {
    lines.add("§bPattern: §f" + patternName + " §7(JSON)");
} else {
    lines.add("§bPattern: §f" + patternName);
}
```

---

### Phase 3: Testing & Validation

#### Test Cases

1. **Pattern Discovery**
   - [ ] Verify all .lua files are discovered
   - [ ] Check logs for "Loaded X Lua patterns" message
   - [ ] Verify PatternRegistry.getPatternIds() returns expected IDs

2. **Pattern Cycling**
   - [ ] Scroll through patterns with mouse wheel
   - [ ] Verify Lua patterns appear in cycle
   - [ ] Verify pattern names display correctly
   - [ ] Verify cycling wraps around correctly

3. **Pattern Execution**
   - [ ] Place blocks with a Lua pattern
   - [ ] Verify pattern actually executes (correct block placement)
   - [ ] Try multiple patterns to ensure they work

4. **Palette Integration**
   - [ ] Set custom palette in GUI
   - [ ] Verify Lua patterns use the correct palette entries
   - [ ] Test with 2-block palette and 10-block palette

5. **Hardcoded Fallback**
   - [ ] Temporarily break registry (delete patterns dir)
   - [ ] Verify hardcoded patterns still work
   - [ ] Verify no crashes

6. **Error Handling**
   - [ ] Create a Lua pattern with syntax error
   - [ ] Verify graceful failure (pattern skipped, not crash)
   - [ ] Verify error message in logs

---

## Alternative Approach: Merge Hardcoded into Registry

Instead of keeping hardcoded patterns, generate them dynamically and register them:

```java
private void registerTestPatterns() {
    if (BetterBuildersWandsMod.patternRegistry == null) {
        return; // Server-side, skip
    }
    
    // Create patterns programmatically
    PatternRegistry registry = BetterBuildersWandsMod.patternRegistry;
    
    // Register checkerboard (if not already loaded from file)
    if (!registry.hasPattern("checkerboard")) {
        int[] cells = {0, 1, 1, 0};
        GridPattern pattern = new GridPattern("Checkerboard", 2, 2, cells);
        registry.registerPattern("checkerboard", pattern);
    }
    
    // ... repeat for other hardcoded patterns ...
}
```

**Pros:**
- Single source of truth (registry)
- Simpler pattern lookup logic
- Hardcoded patterns become "built-in" registry entries

**Cons:**
- Need to add `registerPattern(id, pattern)` method to PatternRegistry
- Slightly more complex registry class

---

## Edge Cases to Handle

### 1. Pattern Name Conflicts
- What if `example_checkerboard.lua` and hardcoded `"checkerboard"` both exist?
- **Solution:** Prefix registry patterns: `"lua:checkerboard"` vs `"builtin:checkerboard"`
- Or: Let file patterns override hardcoded ones

### 2. Invalid Pattern Files
- Syntax errors, missing return statement, etc.
- **Current:** PatternScriptLoader logs error and continues
- **Verify:** Errors don't crash pattern cycling

### 3. Empty Patterns Directory
- No .lua files present
- **Solution:** Hardcoded patterns still work as fallback

### 4. Server-Side Safety
- PatternRegistry should not be instantiated on server
- **Current:** Already annotated `@SideOnly(Side.CLIENT)` in registry
- **Verify:** No server-side access attempts

### 5. Pattern Hot Reload
- If patterns are modified, how to reload?
- **Current:** PatternRegistry has `reload()` method
- **Future:** Wire to command like `/bbw reload-patterns`

---

## Migration Strategy

### Option 1: Immediate Switch (Recommended)
- Implement Phase 1 & 2 together
- Deploy with Lua equivalents of all hardcoded patterns
- Users see expanded pattern list immediately

### Option 2: Gradual Rollout
- Phase 1 only: Load registry but don't use it yet
- Add patterns slowly over multiple updates
- Lower risk but slower adoption

### Option 3: Configuration Flag
- Add config option: `useFilePatterns=true/false`
- Let users opt-in to file-based patterns
- Safety net for cautious deployments

**Recommendation:** Option 1 with hardcoded fallback (hybrid approach).

---

## Documentation Updates Needed

After implementation:

1. **User Guide**
   - How to install custom patterns
   - How to cycle through patterns
   - How to create custom patterns (link to README.txt)

2. **API Reference**
   - Update with pattern registration info
   - Document pattern naming conventions
   - Explain "lua:" prefix

3. **Changelog**
   - "Added: Scriptable Lua patterns"
   - "Added: 12 example patterns"
   - "Changed: Pattern system now loads from files"

---

## Risk Assessment

| Risk | Severity | Mitigation |
|------|----------|------------|
| Breaks existing patterns | HIGH | Keep hardcoded fallback, extensive testing |
| Performance with many patterns | MEDIUM | Patterns loaded once at startup, cached |
| Pattern conflicts/duplicates | LOW | Use prefixes, clear naming convention |
| Server-side crash | LOW | Already client-side only, verify in testing |
| Lua compilation errors | LOW | Try-catch during load, skip bad patterns |

---

## Success Criteria

✅ **Must Have:**
- [ ] Lua patterns appear in pattern cycle
- [ ] Lua patterns execute correctly when selected
- [ ] Palette integration works (patterns use GUI palette)
- [ ] No crashes or errors in normal use
- [ ] Hardcoded patterns still work

✅ **Should Have:**
- [ ] Clear pattern names in UI
- [ ] Error messages for bad patterns
- [ ] Performance acceptable with 20+ patterns

✅ **Nice to Have:**
- [ ] Pattern hot reload command
- [ ] Pattern metadata display
- [ ] Category grouping in UI

---

## Post-Implementation Enhancements

### 1. GUI Pattern Selector
Currently patterns are cycled with scroll wheel. Could add:
- Dropdown menu in GUI
- Search/filter box
- Category tabs (Geometric, Noise, 3D, etc.)

### 2. Pattern Metadata
Add metadata to patterns:
```lua
-- META: author = "Portablejim"
-- META: description = "Simple checkerboard pattern"
-- META: category = "Geometric"
-- META: palette_hint = "2+ blocks recommended"

function pattern(x, y, z, ...)
```

Parse comments and display in tooltip/GUI.

### 3. Pattern Preview
- Render small preview of pattern in GUI
- Show 16x16 block preview
- Update when palette changes

### 4. Pattern Sharing
- Export pattern + palette to shareable file
- Import pattern packs
- Workshop integration (if applicable)

---

## Timeline

- **Phase 1 (Registry Init):** 30 minutes
- **Phase 2 (Wand Integration):** 1-2 hours  
- **Phase 3 (Testing):** 1 hour
- **Bug Fixes & Polish:** 30 minutes

**Total:** 3-4 hours

---

## Conclusion

This integration is **straightforward** and **low-risk** with the hybrid approach. The pattern system is already complete—we're just wiring up the UI to use it instead of hardcoded patterns.

No complex algorithms, no major architectural changes, just connecting two existing systems.
