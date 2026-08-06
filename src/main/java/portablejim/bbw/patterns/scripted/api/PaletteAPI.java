package portablejim.bbw.patterns.scripted.api;

import portablejim.bbw.core.pattern.PaletteEntry;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Palette API for scripted patterns.
 * <p>
 * Provides read-only access to the wand's block palette from Lua scripts.
 * The palette contains blocks that can be placed by the pattern, with each
 * entry having a weight (stack size) that influences weighted random selection.
 * <p>
 * <b>Available in Lua as:</b> {@code palette}
 * <p>
 * <b>Design Principles:</b>
 * <ul>
 *     <li>Immutable: palette cannot be modified from scripts</li>
 *     <li>Deterministic: weighted selection uses pattern seed</li>
 *     <li>Safe: invalid indices return safe default values</li>
 * </ul>
 * <p>
 * <b>Example Usage:</b>
 * <pre>{@code
 * -- Check palette size
 * if palette.size() < 2 then
 *     return 0  -- Only one block type
 * end
 * 
 * -- Use weighted random selection
 * -- Higher stack sizes = higher probability
 * return palette.pickWeighted()
 * 
 * -- Manual weighted logic
 * local weight0 = palette.getWeight(0)
 * local weight1 = palette.getWeight(1)
 * local total = weight0 + weight1
 * 
 * local noise_val = noise.perlin(x, z)
 * local threshold = weight0 / total
 * 
 * if noise_val < threshold then
 *     return 0
 * else
 *     return 1
 * end
 * }</pre>
 *
 * @since 1.0.0
 */
public class PaletteAPI {
    
    private final List<PaletteEntry> entries;
    private final Random random;
    private final int totalWeight;
    
    /**
     * Creates a new PaletteAPI for the given palette entries.
     * <p>
     * The palette is made immutable to prevent modification from scripts.
     * A defensive copy is made to ensure the palette cannot be modified
     * by changes to the original list.
     * The random number generator is seeded for deterministic behavior.
     *
     * @param entries the palette entries (blocks with weights)
     * @param seed the random seed for deterministic weighted selection
     * @throws IllegalArgumentException if entries is null or empty
     */
    public PaletteAPI(List<PaletteEntry> entries, long seed) {
        if (entries == null || entries.isEmpty()) {
            throw new IllegalArgumentException("Palette entries cannot be null or empty");
        }
        
        // Make defensive copy then make it unmodifiable
        this.entries = Collections.unmodifiableList(new java.util.ArrayList<>(entries));
        this.random = new Random(seed);
        
        // Pre-calculate total weight for efficiency
        int sum = 0;
        for (PaletteEntry entry : entries) {
            // Weight is stored as float but represents integer stack size
            sum += (int) entry.weight;
        }
        this.totalWeight = Math.max(1, sum); // Ensure at least 1 to avoid division by zero
    }
    
    /**
     * Returns the number of slots in the palette.
     * <p>
     * Each slot represents a block type that can be placed by the pattern.
     * Slots are indexed from 0 to {@code size() - 1}.
     * <p>
     * <b>Lua Example:</b>
     * <pre>{@code
     * -- Cycle through all palette blocks
     * local index = (x + z) % palette.size()
     * return index
     * 
     * -- Check if we have multiple blocks
     * if palette.size() > 1 then
     *     -- Use weighted selection
     *     return palette.pickWeighted()
     * else
     *     -- Only one block available
     *     return 0
     * end
     * }</pre>
     *
     * @return the number of palette slots (always >= 1)
     */
    public int size() {
        return entries.size();
    }
    
    /**
     * Returns the weight (stack size) of a palette slot.
     * <p>
     * The weight represents how many blocks are in the stack for that slot.
     * Higher weights mean the block is more likely to be selected by
     * {@link #pickWeighted()}.
     * <p>
     * <b>Behavior:</b>
     * <ul>
     *     <li>Valid index: returns weight (1-64 typically)</li>
     *     <li>Invalid index (negative or >= size): returns 0</li>
     *     <li>Gap entries: may return 0</li>
     * </ul>
     * <p>
     * <b>Lua Example:</b>
     * <pre>{@code
     * -- Check if a slot has blocks
     * if palette.getWeight(1) > 0 then
     *     -- Slot 1 is available
     * end
     * 
     * -- Calculate probability manually
     * local w0 = palette.getWeight(0)
     * local w1 = palette.getWeight(1)
     * local total = w0 + w1
     * local probability = w0 / total  -- probability of block 0
     * 
     * -- Custom weighted noise
     * local noise_val = noise.perlin(x, z)
     * local threshold = w0 / total
     * 
     * if noise_val < threshold then
     *     return 0
     * else
     *     return 1
     * end
     * }</pre>
     *
     * @param index the palette slot index (0-based)
     * @return the weight of the slot, or 0 if index is invalid
     */
    public int getWeight(int index) {
        if (index < 0 || index >= entries.size()) {
            return 0;
        }
        
        // Weight is stored as float but represents integer stack size
        return (int) entries.get(index).weight;
    }
    
    /**
     * Selects a palette index using weighted random selection.
     * <p>
     * Each slot's probability of being selected is proportional to its weight
     * (stack size). For example:
     * <ul>
     *     <li>Slot 0 with weight 80, Slot 1 with weight 20</li>
     *     <li>Total weight = 100</li>
     *     <li>Slot 0 has 80% chance, Slot 1 has 20% chance</li>
     * </ul>
     * <p>
     * <b>Properties:</b>
     * <ul>
     *     <li>Deterministic: same seed produces same sequence</li>
     *     <li>Fair: probability matches weight ratio exactly over many calls</li>
     *     <li>Safe: always returns valid index [0, size-1]</li>
     * </ul>
     * <p>
     * <b>Algorithm:</b>
     * <ol>
     *     <li>Generate random number R in range [0, totalWeight)</li>
     *     <li>Iterate through slots, accumulating weights</li>
     *     <li>Return slot where cumulative weight exceeds R</li>
     * </ol>
     * <p>
     * <b>Lua Example:</b>
     * <pre>{@code
     * -- Simple weighted random pattern
     * function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
     *     return palette.pickWeighted()
     * end
     * 
     * -- Weighted random with noise zones
     * function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
     *     local zone = noise.perlin(x * 0.02, z * 0.02)
     *     
     *     if zone > 0.5 then
     *         -- High zone: mostly block 0
     *         if math.random() < 0.8 then
     *             return 0
     *         else
     *             return 1
     *         end
     *     else
     *         -- Low zone: use weighted distribution
     *         return palette.pickWeighted()
     *     end
     * end
     * 
     * -- Organic scattered pattern
     * function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
     *     local density = noise.perlin(x * 0.05, z * 0.05)
     *     
     *     -- Higher density = more varied blocks
     *     if math.abs(density) > 0.3 then
     *         return palette.pickWeighted()
     *     else
     *         return 0  -- Base block
     *     end
     * end
     * }</pre>
     * <p>
     * <b>Note:</b> This method maintains internal state (Random instance).
     * Each call advances the random sequence, ensuring deterministic but
     * varied results across multiple calls.
     *
     * @return a palette index selected by weighted random (0 to size-1)
     */
    public int pickWeighted() {
        // Handle edge case: if total weight is 0 or 1, return first entry
        if (totalWeight <= 1) {
            return 0;
        }
        
        // Generate random value in range [0, totalWeight)
        int rand = random.nextInt(totalWeight);
        
        // Find the slot that contains this random value
        int cumulative = 0;
        for (int i = 0; i < entries.size(); i++) {
            cumulative += (int) entries.get(i).weight;
            if (rand < cumulative) {
                return i;
            }
        }
        
        // Fallback (should never happen with correct math)
        return entries.size() - 1;
    }
    
    /**
     * Returns the total weight of all palette entries.
     * <p>
     * This is the sum of all slot weights and represents the denominator
     * in probability calculations.
     * <p>
     * <b>Note:</b> This method is package-private for testing purposes.
     *
     * @return the total weight of all entries
     */
    int getTotalWeight() {
        return totalWeight;
    }
}
