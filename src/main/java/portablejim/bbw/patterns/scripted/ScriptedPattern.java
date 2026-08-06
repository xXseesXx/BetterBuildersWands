package portablejim.bbw.patterns.scripted;

import java.util.ArrayList;
import java.util.List;

import portablejim.bbw.core.pattern.IPlacementPattern;
import portablejim.bbw.core.pattern.PaletteEntry;
import portablejim.bbw.core.pattern.PatternPalette;
import portablejim.bbw.patterns.scripted.api.PaletteAPI;

/**
 * Implementation of IPlacementPattern that executes Lua scripts to determine block placement.
 * <p>
 * This class bridges the existing wand system with the scripting engine. It:
 * <ul>
 * <li>Converts IPlacementPattern coordinates (relU, relV) to 3D world coordinates for scripts</li>
 * <li>Executes the compiled Lua script for each block position</li>
 * <li>Handles script errors gracefully with a fallback pattern</li>
 * <li>Manages script engine lifecycle via the engine pool</li>
 * </ul>
 * <p>
 * <b>Coordinate System:</b>
 * <p>
 * The wand system uses a 2D placement plane with (relU, relV) coordinates. ScriptedPattern maps these to 3D world
 * coordinates by treating the plane as the XZ plane with Y=0:
 * <ul>
 * <li>x = relU</li>
 * <li>y = 0 (fixed)</li>
 * <li>z = relV</li>
 * <li>relX = relU</li>
 * <li>relY = 0</li>
 * <li>relZ = relV</li>
 * </ul>
 * <p>
 * Scripts can use both absolute world coordinates (x, y, z) and relative coordinates (relX, relY, relZ) for pattern
 * logic.
 * <p>
 * <b>Error Handling:</b>
 * <p>
 * If script execution fails (syntax error, runtime error, timeout), ScriptedPattern falls back to a simple checkerboard
 * pattern to ensure the wand remains functional. Errors are logged to the console but do not crash the game.
 * <p>
 * <b>Thread Safety:</b>
 * <p>
 * This class is thread-safe. Each pattern execution acquires a ScriptEngine from the pool, uses it exclusively for that
 * execution, then releases it back to the pool.
 * 
 * @see IPlacementPattern
 * @see ScriptEngine
 * @see ScriptEnginePool
 * @since 1.0.0
 */
public class ScriptedPattern implements IPlacementPattern {

    private final CompiledScript script;
    private final String name;
    private boolean hasErrored;
    private String lastError;

    /**
     * Create a new scripted pattern.
     * 
     * @param script The compiled Lua script containing the pattern function
     * @param name   The pattern name (for display and error reporting)
     * @throws IllegalArgumentException if script or name is null
     */
    public ScriptedPattern(CompiledScript script, String name) {
        if (script == null) {
            throw new IllegalArgumentException("Script cannot be null");
        }
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be null or empty");
        }

        this.script = script;
        this.name = name;
        this.hasErrored = false;
        this.lastError = null;
    }

    @Override
    public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
        // Convert 2D plane coordinates to 3D coordinates for the script
        // We treat the placement plane as the XZ plane with Y=0
        int x = relU;
        int y = 0;
        int z = relV;
        int relX = relU;
        int relY = 0;
        int relZ = relV;

        // Acquire a script engine from the pool
        ScriptEngine engine = ScriptEnginePool.getInstance().acquire();

        try {
            // Create PaletteAPI wrapper from the PatternPalette
            List<PaletteEntry> entryList = new ArrayList<>();
            for (PaletteEntry entry : palette.getEntries()) {
                entryList.add(entry);
            }
            PaletteAPI paletteAPI = new PaletteAPI(entryList, worldSeed);

            // Execute the pattern function
            int paletteIndex = engine.executePattern(script, x, y, z, relX, relY, relZ, paletteAPI, worldSeed);

            // Handle the return value
            if (paletteIndex < 0) {
                // Script returned nil or negative = gap
                return PaletteEntry.gap();
            }

            // Get the non-gap entry at this index
            // This allows scripts to use 0, 1, 2... for first, second, third blocks
            return palette.getNonGap(paletteIndex);

        } catch (ScriptException e) {
            // Log error on first occurrence
            if (!hasErrored) {
                hasErrored = true;
                lastError = e.getMessage();
                System.err.println("[Better Builder's Wands] " + lastError);
                System.err.println("[Better Builder's Wands] Falling back to checkerboard pattern for: " + name);
            }

            // Fallback to simple checkerboard pattern
            return fallbackPattern(relU, relV, palette);

        } finally {
            // Always release the engine back to the pool
            ScriptEnginePool.getInstance().release(engine);
        }
    }

    /**
     * Fallback pattern used when script execution fails. Uses a simple checkerboard pattern to ensure the wand remains
     * functional even with broken scripts.
     * 
     * @param relU    U coordinate on placement plane
     * @param relV    V coordinate on placement plane
     * @param palette The palette to sample from
     * @return A palette entry for this position
     */
    private PaletteEntry fallbackPattern(int relU, int relV, PatternPalette palette) {
        // Simple checkerboard pattern alternating between first two non-gap entries
        int nonGapCount = palette.getNonGapCount();

        if (nonGapCount == 0) {
            return PaletteEntry.gap();
        } else if (nonGapCount == 1) {
            return palette.getNonGap(0);
        } else {
            // Checkerboard using first two blocks
            int index = (relU + relV) % 2;
            return palette.getNonGap(index);
        }
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Check if this pattern has encountered an error during execution.
     * 
     * @return true if an error has occurred, false otherwise
     */
    public boolean hasErrored() {
        return hasErrored;
    }

    /**
     * Get the last error message from script execution.
     * 
     * @return The error message, or null if no error has occurred
     */
    public String getLastError() {
        return lastError;
    }

    /**
     * Get the compiled script used by this pattern.
     * 
     * @return The compiled script
     */
    public CompiledScript getScript() {
        return script;
    }

    @Override
    public String toString() {
        return String
                .format("ScriptedPattern{name='%s', script='%s', hasErrored=%s}", name, script.getName(), hasErrored);
    }
}
