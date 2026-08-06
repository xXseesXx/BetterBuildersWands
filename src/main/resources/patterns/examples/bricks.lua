--[[
    Pattern: Bricks with Mortar
    Author: Better Builder's Wands Team
    Description: Classic brick wall pattern with offset rows and mortar lines
    
    Palette Required:
        - Slot 0: Brick material (e.g., Brick Block)
        - Slot 1: Mortar material (e.g., Stone or Concrete)
    
    Complexity: INTERMEDIATE
    Performance: EXCELLENT (simple modulo math)
    
    Customization:
        - Change brickWidth/brickHeight for different brick sizes
        - Modify offset calculation for different stacking patterns
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Brick dimensions
    local brickWidth = 4
    local brickHeight = 2
    
    -- Calculate position within current brick
    local brickX = relX % brickWidth
    local brickY = relY % brickHeight
    
    -- Calculate which row we're in (for offset)
    local rowOffset = math.floor(relY / brickHeight) % 2
    
    -- Offset alternate rows by half brick width for classic brick pattern
    if rowOffset == 1 then
        brickX = (relX + 2) % brickWidth
    end
    
    -- Place mortar on brick edges
    if brickX == 0 or brickY == 0 then
        return 1  -- Mortar (edges of bricks)
    else
        return 0  -- Brick (interior)
    end
end

return pattern
