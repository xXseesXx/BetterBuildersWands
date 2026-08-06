-- Coordinate Debug Pattern
-- This pattern will help visualize the coordinate system issue
--
-- Expected behavior:
-- FIXED mode: x should equal relX (both relative to start)
-- WORLD mode: x should be absolute world coords, relX should be relative
--
-- Actual behavior (bug):
-- Both modes: x always equals relX

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- This pattern alternates based on whether x and relX are different
    
    -- In WORLD mode, x and relX SHOULD be different
    -- In FIXED mode, x and relX SHOULD be the same
    
    if x == relX then
        -- If they're the same, use checkerboard pattern (this is what happens now in BOTH modes)
        return (relX + relZ) % palette.count()
    else
        -- If they're different, use striped pattern (this SHOULD happen in WORLD mode)
        return (x) % palette.count()
    end
end

return pattern
