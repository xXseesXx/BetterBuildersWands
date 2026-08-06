--[[
    Pattern: Natural Stone Mix
    Author: Better Builder's Wands Team
    Description: Creates a natural-looking stone pattern using Perlin noise
                 to blend multiple stone types smoothly
    
    Palette Required:
        - Slot 0: Stone
        - Slot 1: Cobblestone
        - Slot 2: Andesite
        - Slot 3: Gravel (optional, used for lowest noise values)
    
    Complexity: INTERMEDIATE
    Performance: GOOD (single Perlin noise call)
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Use Perlin noise to create smooth, natural-looking variation
    -- Scale factor 0.05 creates gentle, rolling patterns
    local value = noise.perlin(x * 0.05, z * 0.05)
    
    -- Map noise range [-1, 1] to palette indices
    -- Higher values = stone, lower values = other materials
    if value > 0.3 then
        return 0  -- Stone (40% of blocks)
    elseif value > 0 then
        return 1  -- Cobblestone (30% of blocks)
    elseif value > -0.3 then
        return 2  -- Andesite (20% of blocks)
    else
        return 3  -- Gravel (10% of blocks)
    end
end

return pattern
