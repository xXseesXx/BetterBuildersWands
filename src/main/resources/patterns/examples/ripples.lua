--[[
    Pattern: Ripples
    Author: Better Builder's Wands Team
    Description: Creates concentric circles emanating from the origin,
                 like ripples on water. Uses sine waves for smooth transitions.
    
    Palette Required:
        - Slot 0: Center/bright ring material (e.g., Glowstone)
        - Slot 1: Middle ring material (e.g., Quartz)
        - Slot 2: Outer ring material (e.g., Stone)
    
    Complexity: INTERMEDIATE
    Performance: EXCELLENT (simple math, no noise)
    
    Tips: Adjust the multiplier in math.sin() to change ripple frequency
          Larger values = more rings, smaller values = fewer rings
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Calculate distance from origin (pattern center)
    local dist = math.sqrt(relX * relX + relZ * relZ)
    
    -- Create sine wave based on distance
    -- Multiplier 0.3 controls ripple frequency
    local wave = math.sin(dist * 0.3)
    
    -- Map sine wave [-1, 1] to discrete palette indices
    if wave > 0.5 then
        return 0  -- Bright rings
    elseif wave > 0 then
        return 1  -- Middle rings
    else
        return 2  -- Dark rings
    end
end

return pattern
