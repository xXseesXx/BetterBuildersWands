# Troubleshooting Guide - Lua Pattern Scripts

Quick solutions to common problems when creating custom patterns.

---

## Table of Contents

1. [Compilation Errors](#compilation-errors)
2. [Runtime Errors](#runtime-errors)
3. [Pattern Not Working](#pattern-not-working)
4. [Performance Issues](#performance-issues)
5. [Common Mistakes](#common-mistakes)
6. [Debug Tips](#debug-tips)

---

## Compilation Errors

### Error: "Script must return a function"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Script must return a function
```

**Cause:** Missing `return pattern` statement at end of file.

**Fix:**
```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return 0
end

return pattern  -- ← ADD THIS
```

**Note:** The `return pattern` must be OUTSIDE the function definition.

---

### Error: "Unexpected end of file"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Line 15: Unexpected end of file
```

**Cause:** Missing `end` keyword for a block (function, if, for, while).

**Fix:** Check that every block has a matching `end`:
```lua
function pattern(...)
    if condition then
        -- code
    end  -- ← if needs end
end      -- ← function needs end

return pattern
```

**Tip:** Count your `function`/`if`/`for`/`while` statements and make sure each has an `end`.

---

### Error: "Unexpected symbol near..."

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Line 5: Unexpected symbol near '='
```

**Cause:** Syntax error in Lua code.

**Common Causes:**
- Missing `then` after `if`: `if x > 0 then` (not `if x > 0`)
- Missing `do` after `while`: `while condition do` (not `while condition`)
- Wrong comparison: Use `==` (not `=`) for equality
- Wrong not-equals: Use `~=` (not `!=`)

**Fix:**
```lua
-- WRONG
if x > 0
    return 1
end

-- CORRECT
if x > 0 then
    return 1
end
```

---

## Runtime Errors

### Error: "Execution timeout"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Line 10: Execution timeout (took too long)
  Hint: Simplify calculations or reduce loop iterations
```

**Cause:** Pattern takes longer than 5 milliseconds to execute.

**Common Causes:**
1. Infinite loops
2. Large loops
3. Too many noise octaves
4. Complex nested calculations

**Fix 1: Remove infinite loops**
```lua
-- WRONG - infinite loop
while true do
    -- code
end

-- CORRECT - use return instead
if condition then
    return 0
else
    return 1
end
```

**Fix 2: Reduce loop iterations**
```lua
-- WRONG - too many iterations
for i = 1, 10000 do
    result = result + noise.perlin(i, i)
end

-- CORRECT - fewer iterations or no loop
local value = noise.perlin(x, z)
return value > 0 and 0 or 1
```

**Fix 3: Reduce noise octaves**
```lua
-- SLOW
local value = noise.fbm(x, z, 8)  -- 8 octaves

-- FAST
local value = noise.fbm(x, z, 3)  -- 3 octaves
```

---

### Error: "Invalid return type"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Invalid return type (expected number or nil, got string)
```

**Cause:** Pattern returned something other than a number or nil.

**Fix:**
```lua
-- WRONG
return "stone"       -- String
return true          -- Boolean
return {1, 2, 3}     -- Table

-- CORRECT
return 0             -- Number (palette index)
return 1             -- Number
return nil           -- Nil (gap)
```

---

### Error: "Attempt to call forbidden function"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Attempt to access forbidden function 'io.open'
```

**Cause:** Tried to use blocked library (io, os, require, etc.).

**Forbidden Operations:**
- File I/O: `io.open()`, `io.read()`, `io.write()`
- OS commands: `os.execute()`, `os.getenv()`, `os.exit()`
- Module loading: `require()`, `dofile()`, `loadfile()`

**Fix:** Use only allowed APIs (noise, palette, util, math).

---

### Error: "Division by zero"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Line 8: Division by zero
```

**Cause:** Divided by a variable that was zero.

**Fix:**
```lua
-- WRONG
local result = 10 / x  -- x might be 0

-- CORRECT - check first
local result = 0
if x ~= 0 then
    result = 10 / x
end

-- ALTERNATIVE - use max
local result = 10 / math.max(x, 0.001)
```

---

### Error: "Attempt to index nil value"

**Symptom:**
```
[Better Builder's Wands] Error in pattern 'mypattern.lua':
  Line 12: Attempt to index nil value
```

**Cause:** Tried to access a field on nil (undefined variable).

**Common Causes:**
- Typo in API name: `nois.perlin()` instead of `noise.perlin()`
- Accessing undefined variable
- Missing parameter

**Fix:**
```lua
-- WRONG - typo
local value = nois.perlin(x, z)  -- 'nois' is nil

-- CORRECT
local value = noise.perlin(x, z)
```

---

## Pattern Not Working

### Pattern loads but doesn't work as expected

**Diagnostic Questions:**
1. Is the palette correct? (Check wand inventory)
2. Are coordinates correct? (World vs relative)
3. Is noise scale correct? (Try different multipliers)
4. Is return value in range? (0 to palette.size()-1)

**Debug Approach:**

**Step 1: Test with simple constant**
```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return 0  -- Always first block
end
return pattern
```
If this works, the problem is in your logic.

**Step 2: Test coordinates**
```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Use relative coordinates for simple checkerboard
    return (relX + relZ) % 2
end
return pattern
```

**Step 3: Test noise**
```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local value = noise.perlin(x * 0.1, z * 0.1)
    return value > 0 and 0 or 1
end
return pattern
```

---

### Pattern produces wrong blocks

**Cause:** Return value doesn't match expected palette slot.

**Remember:** Palette indices are 0-based!
- First block = index 0
- Second block = index 1
- Third block = index 2

**Fix:**
```lua
-- If palette has 3 blocks (indices 0, 1, 2)
if value > 0.5 then
    return 0  -- First block
elseif value > 0 then
    return 1  -- Second block
else
    return 2  -- Third block
end
```

**Tip:** Use `palette.size()` to avoid hardcoding:
```lua
local index = math.floor(value * palette.size())
index = math.min(index, palette.size() - 1)  -- Clamp to valid range
return index
```

---

### Pattern produces all gaps (no blocks)

**Cause:** Pattern always returns nil or negative number.

**Fix:** Make sure pattern returns valid index (0 or higher):
```lua
-- WRONG - always nil
return nil

-- WRONG - negative
return -1

-- CORRECT
return 0  -- or any valid palette index
```

---

### Pattern creates random blocks in wrong places

**Cause:** Using `math.random()` with world coordinates instead of pattern seed.

**Fix:** Use hash or noise for deterministic patterns:
```lua
-- WRONG - not deterministic
if math.random() > 0.5 then
    return 0
end

-- CORRECT - deterministic with hash
if util.hash(x, z) % 2 == 0 then
    return 0
end

-- CORRECT - deterministic with noise
if noise.perlin(x * 0.1, z * 0.1) > 0 then
    return 0
end
```

---

## Performance Issues

### Wand placement is slow/laggy

**Symptom:** Game stutters or freezes when using pattern wand.

**Common Causes:**
1. Too many noise octaves
2. Complex loops
3. Many expensive calculations

**Fix:**

**Reduce octaves:**
```lua
-- SLOW
noise.fbm(x, z, 8)

-- FAST
noise.fbm(x, z, 3)
```

**Cache calculations:**
```lua
-- SLOW - calculates twice
if noise.perlin(x * 0.1, z * 0.1) > 0.5 then
    return 0
else
    return noise.perlin(x * 0.1, z * 0.1) < 0 and 1 or 2
end

-- FAST - calculates once
local value = noise.perlin(x * 0.1, z * 0.1)
if value > 0.5 then
    return 0
elseif value < 0 then
    return 1
else
    return 2
end
```

**Simplify logic:**
```lua
-- COMPLEX
local result = 0
for i = 1, 100 do
    result = result + noise.perlin(x + i, z + i)
end
return math.floor(result / 100)

-- SIMPLE
local value = noise.perlin(x, z)
return value > 0 and 0 or 1
```

---

## Common Mistakes

### Using wrong comparison operators

Lua uses different operators than some languages:

| Operation | Lua | Java/C |
|-----------|-----|--------|
| Equal | `==` | `==` |
| Not equal | `~=` | `!=` |
| Not | `not` | `!` |
| And | `and` | `&&` |
| Or | `or` | `\|\|` |

**Wrong:**
```lua
if x != 5 then      -- Syntax error
if !condition then  -- Syntax error
```

**Correct:**
```lua
if x ~= 5 then
if not condition then
```

---

### Forgetting `then` in if statements

**Wrong:**
```lua
if x > 0
    return 1
end
```

**Correct:**
```lua
if x > 0 then
    return 1
end
```

---

### Using assignment instead of comparison

**Wrong:**
```lua
if x = 5 then  -- This assigns 5 to x!
    return 1
end
```

**Correct:**
```lua
if x == 5 then  -- This compares x to 5
    return 1
end
```

---

### Off-by-one errors with modulo

**Problem:** Modulo with palette size can return out-of-range index.

**Wrong:**
```lua
-- If palette.size() = 3, this returns 0,1,2,3,4,...
return someValue % palette.size()  -- Can be >= size!
```

**Correct:**
```lua
-- Ensure result is in range [0, size-1]
local index = math.floor(someValue) % palette.size()
return index
```

---

## Debug Tips

### Add temporary debug output

While Lua `print()` output may not be visible, you can debug using pattern output:

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Debug: visualize coordinates
    -- First 5 blocks in X = block 0, rest = block 1
    if relX < 5 then
        return 0  -- Visual marker
    else
        return 1
    end
end
```

### Test with minimal palette

Test patterns with just 2-3 blocks to see results clearly.

### Test on small builds first

Don't test on a 100x100 area! Start with 5x5 or 10x10.

### Isolate the problem

Comment out code to find what causes the error:

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Start simple
    -- return 0  -- Works? Pattern loads correctly
    
    -- Add one feature at a time
    -- local value = noise.perlin(x, z)  -- Works? Noise is fine
    -- return value > 0 and 0 or 1       -- Works? Logic is fine
    
    -- Your full pattern
    -- ...
end
```

### Check coordinate scaling

If pattern looks too noisy or too uniform:

```lua
-- TOO NOISY (too large multiplier)
noise.perlin(x * 10, z * 10)

-- TOO UNIFORM (too small multiplier)
noise.perlin(x * 0.001, z * 0.001)

-- GOOD (experiment with 0.01 - 0.2)
noise.perlin(x * 0.1, z * 0.1)
```

---

## Still Having Issues?

1. **Check example patterns** in `patterns/examples/` directory
2. **Read API Reference** for correct function usage
3. **Test in creative mode** for faster iteration
4. **Join community** for help (GTNH Discord, mod forums)
5. **Report bugs** on the mod's GitHub issues page

---

## See Also

- [Pattern Authoring Guide](../src/main/resources/patterns/examples/README.txt)
- [API Reference](API_REFERENCE.md)
- [Example Patterns](../src/main/resources/patterns/examples/)
