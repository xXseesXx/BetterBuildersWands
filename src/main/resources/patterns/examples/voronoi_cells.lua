--[[
    Pattern: Voronoi Cells
    Author: Better Builder's Wands Team
    Description: Creates organic cellular patterns using Voronoi noise.
                 Each cell is a different palette entry, creating natural-looking
                 divisions like dragon scales or cracked earth.
    
    Palette Required:
        - Works with any number of palette slots
        - Each cell will cycle through available materials
        - Recommended: 3-5 different block types for variety
    
    Complexity: ADVANCED
    Performance: GOOD (single Voronoi call)
    
    Tips: 
        - Adjust the scale multiplier (0.1) to change cell size
        - Smaller values = larger cells
        - Larger values = smaller cells
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Get Voronoi cell ID for this position
    -- Scale factor 0.1 controls cell size
    local cellId = noise.voronoi(x * 0.1, z * 0.1)
    
    -- Map cell ID to palette indices
    -- Modulo ensures we stay within palette bounds
    return cellId % palette.size()
end

return pattern
