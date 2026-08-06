# World Coordinate Fix - Implementation Checklist

Track progress on fixing the world coordinate system bug.

## Phase 1: Core Interface Changes
- [ ] 1.1 Update `IPlacementPattern` interface signature
- [ ] 1.2 Update `PatternWandWorker` to pass world coords
- [ ] 1.3 Remove `setNoiseOffset()` logic
- [ ] 1.4 Remove call to `setNoiseOffset()` in `ItemPatternWand`

## Phase 2: Update Built-in Patterns
- [ ] 2.1 Update `GridPattern` (keep FIXED behavior)
- [ ] 2.2 Update `NoisePattern` (add useWorldCoords flag)
- [ ] 2.3 Update `RandomPattern` (use world coords for seed)
- [ ] 2.4 Update `GradientNoisePattern` (add useWorldCoords flag)
- [ ] 2.5 Update `ScaledPattern` (pass through scaled coords)
- [ ] 2.6 Update `CompositePattern` (pass through coords)

## Phase 3: Fix ScriptedPattern
- [ ] 3.1 Update `ScriptedPattern.sample()` signature
- [ ] 3.2 Fix coordinate mapping (x=worldX, relX=relU)
- [ ] 3.3 Update existing tests
- [ ] 3.4 Add test: `testWorldVsRelativeCoordinates()`
- [ ] 3.5 Add test: `testWorldCoordinateSeamless()`

## Phase 4: Pattern Loaders
- [ ] 4.1 Check `PatternScriptLoader` (should auto-work)
- [ ] 4.2 Check for JSON/config loaders
- [ ] 4.3 Add `useWorldCoords` config support if needed

## Phase 5: Documentation
- [ ] 5.1 Update `API_REFERENCE.md` with coordinate systems
- [ ] 5.2 Update example `README.txt` 
- [ ] 5.3 Create `MIGRATION_v0.1.4_to_v0.1.5.md`
- [ ] 5.4 Update `COORDINATE_SYSTEM_BUG.md` status

## Phase 6: Testing
- [ ] 6.1 Run all unit tests
- [ ] 6.2 Fix any broken tests
- [ ] 6.3 Manual in-game test: FIXED mode
- [ ] 6.4 Manual in-game test: WORLD mode (seamless)
- [ ] 6.5 Manual in-game test: Script coordinates
- [ ] 6.6 Performance test (verify no regression)

## Phase 7: Example Patterns
- [ ] 7.1 Create `world_aligned_grid.lua`
- [ ] 7.2 Create `seamless_noise.lua`
- [ ] 7.3 Create `centered_vs_world.lua`
- [ ] 7.4 Update `coordinate_debug.lua` to verify fix

## Validation
- [ ] All tests pass
- [ ] WORLD mode creates seamless patterns
- [ ] Scripts receive x != relX
- [ ] No performance regression
- [ ] Documentation complete
- [ ] Ready for PR

## Notes

**Started:** [DATE]
**Completed:** [DATE]
**Estimated Time:** 14-19 hours
**Actual Time:** [HOURS]

**Issues encountered:**
- [List any blockers or problems]

**Decisions made:**
- [Any design decisions that differ from plan]

---

Progress: 0/30 tasks complete (0%)
