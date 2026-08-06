package portablejim.bbw.core.pattern;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import portablejim.bbw.BetterBuildersWandsMod;
import portablejim.bbw.patterns.scripted.PatternLoadException;
import portablejim.bbw.patterns.scripted.PatternScriptLoader;
import portablejim.bbw.patterns.scripted.ScriptedPattern;

/**
 * Client-side only pattern registry for loading player-authored pattern definitions from JSON and Lua. Implements
 * CLIENT_AUTHORITATIVE_PATTERN_SPEC v2.0.0, section 4.
 * <p>
 * Supports two pattern types:
 * <ul>
 * <li>JSON patterns: Static grid-based patterns defined in {@code .json} files</li>
 * <li>Lua patterns: Programmable patterns defined in {@code .lua} scripts</li>
 * </ul>
 * <p>
 * Lua patterns are registered with a "lua:" prefix (e.g., "lua:checkerboard") to distinguish them from JSON patterns.
 * <p>
 * Server never sees or parses these files - only final (pos, paletteIdx) pairs from client.
 */
@SideOnly(Side.CLIENT)
public class PatternRegistry {

    private static final String PATTERN_DIR = "config/betterbuilderswands/patterns";
    private static final Gson GSON = new Gson();
    private static final JsonParser JSON_PARSER = new JsonParser();

    private final Map<String, IPlacementPattern> patterns = new HashMap<>();
    private PatternScriptLoader scriptLoader;

    /**
     * Load all pattern definitions from config/betterbuilderswands/patterns/*.json and *.lua
     */
    public void loadPatterns() {
        patterns.clear();

        File patternDir = new File(PATTERN_DIR);
        if (!patternDir.exists()) {
            patternDir.mkdirs();
            BetterBuildersWandsMod.logger.info("Created pattern directory: " + PATTERN_DIR);
        }

        // Initialize script loader if not already done
        if (scriptLoader == null) {
            File configDir = patternDir.getParentFile(); // Get config/betterbuilderswands/
            scriptLoader = new PatternScriptLoader(configDir);
        }

        // Load JSON patterns
        int jsonCount = loadJsonPatterns(patternDir);

        // Load Lua patterns
        int luaCount = loadLuaPatterns();

        BetterBuildersWandsMod.logger.info("Loaded " + jsonCount + " JSON patterns and " + luaCount + " Lua patterns");
    }

    /**
     * Load JSON pattern definitions.
     * 
     * @param patternDir Pattern directory
     * @return Number of patterns loaded
     */
    private int loadJsonPatterns(File patternDir) {
        File[] jsonFiles = patternDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".json"));
        if (jsonFiles == null || jsonFiles.length == 0) {
            BetterBuildersWandsMod.logger.info("No JSON pattern definitions found in " + PATTERN_DIR);
            return 0;
        }

        int loaded = 0;
        for (File jsonFile : jsonFiles) {
            try {
                loadPattern(jsonFile);
                loaded++;
            } catch (Exception e) {
                BetterBuildersWandsMod.logger
                        .error("Failed to load pattern from " + jsonFile.getName() + ": " + e.getMessage());
                // Continue loading other patterns
            }
        }

        return loaded;
    }

    /**
     * Load Lua pattern scripts.
     * 
     * @return Number of patterns loaded
     */
    private int loadLuaPatterns() {
        if (scriptLoader == null) {
            return 0;
        }

        java.util.List<File> luaFiles = scriptLoader.discoverPatterns();
        if (luaFiles.isEmpty()) {
            BetterBuildersWandsMod.logger.info("No Lua pattern scripts found in " + PATTERN_DIR);
            return 0;
        }

        int loaded = 0;
        for (File luaFile : luaFiles) {
            try {
                String patternName = scriptLoader.getPatternName(luaFile);
                ScriptedPattern pattern = scriptLoader.loadPattern(patternName);

                // Register with "lua:" prefix to distinguish from JSON patterns
                patterns.put("lua:" + patternName, pattern);
                loaded++;

                BetterBuildersWandsMod.logger.info("Loaded Lua pattern: " + patternName);

            } catch (PatternLoadException e) {
                BetterBuildersWandsMod.logger.error(e.getUserMessage());
                // Continue loading other patterns
            }
        }

        return loaded;
    }

    /**
     * Load a single pattern definition from JSON file.
     */
    private void loadPattern(File jsonFile) throws IOException {
        FileReader reader = new FileReader(jsonFile);
        JsonObject root = JSON_PARSER.parse(reader).getAsJsonObject();
        reader.close();

        // Validate schema version
        if (!root.has("schemaVersion") || root.get("schemaVersion").getAsInt() != 1) {
            throw new IllegalArgumentException("Unsupported schema version");
        }

        // Extract basic fields
        String id = root.get("id").getAsString();
        String displayName = root.get("displayName").getAsString();
        String type = root.get("type").getAsString();
        JsonObject params = root.getAsJsonObject("params");

        // Create pattern based on type
        IPlacementPattern pattern = createPattern(id, displayName, type, params);
        if (pattern != null) {
            patterns.put(id, pattern);
            BetterBuildersWandsMod.logger.info("Registered pattern: " + id + " (" + displayName + ")");
        }
    }

    /**
     * Create a pattern instance from JSON parameters. Spec section 4.2 - type-specific params.
     */
    private IPlacementPattern createPattern(String id, String displayName, String type, JsonObject params) {
        try {
            switch (type.toLowerCase()) {
                case "grid":
                    return createGridPattern(displayName, params);
                case "noise":
                    return createNoisePattern(displayName, params);
                case "gradient_noise":
                    return createGradientNoisePattern(displayName, params);
                case "random":
                    return createRandomPattern(displayName, params);
                case "scaled":
                    return createScaledPattern(displayName, params);
                case "composite":
                    return createCompositePattern(displayName, params);
                default:
                    BetterBuildersWandsMod.logger.warn("Unknown pattern type: " + type);
                    return null;
            }
        } catch (Exception e) {
            BetterBuildersWandsMod.logger.error("Failed to create pattern " + id + ": " + e.getMessage());
            return null;
        }
    }

    private IPlacementPattern createGridPattern(String displayName, JsonObject params) {
        int tileWidth = params.get("tileWidth").getAsInt();
        int tileHeight = params.get("tileHeight").getAsInt();
        String mode = params.has("mode") ? params.get("mode").getAsString() : "checker";

        // Validate dimensions
        if (tileWidth < 1 || tileWidth > 16 || tileHeight < 1 || tileHeight > 16) {
            throw new IllegalArgumentException("Grid dimensions must be 1-16");
        }

        // Generate pattern cells based on mode
        int[] cells = generateGridCells(tileWidth, tileHeight, mode);
        return new GridPattern(displayName, tileWidth, tileHeight, cells);
    }

    /**
     * Generate grid pattern cells based on mode.
     */
    private int[] generateGridCells(int width, int height, String mode) {
        int[] cells = new int[width * height];

        switch (mode.toLowerCase()) {
            case "checker":
                // Checkerboard pattern
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        cells[y * width + x] = (x + y) % 2;
                    }
                }
                break;

            case "stripe":
                // Horizontal stripes
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        cells[y * width + x] = y % 2;
                    }
                }
                break;

            case "frame":
                // Border frame
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        boolean isEdge = (x == 0 || x == width - 1 || y == 0 || y == height - 1);
                        cells[y * width + x] = isEdge ? 0 : 1;
                    }
                }
                break;

            case "diagonal":
                // Diagonal stripes
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        cells[y * width + x] = (x + height - 1 - y) % 2;
                    }
                }
                break;

            default:
                // Default to checkerboard
                return generateGridCells(width, height, "checker");
        }

        return cells;
    }

    private IPlacementPattern createNoisePattern(String displayName, JsonObject params) {
        double frequency = params.get("frequency").getAsDouble();
        int octaves = params.get("octaves").getAsInt();
        long seed = params.has("seed") ? params.get("seed").getAsLong() : System.currentTimeMillis();

        // Validate parameters
        if (frequency <= 0 || frequency > 1.0) {
            throw new IllegalArgumentException("Frequency must be 0-1");
        }
        if (octaves < 1 || octaves > 8) {
            throw new IllegalArgumentException("Octaves must be 1-8");
        }

        return new NoisePattern(displayName, frequency, octaves, seed);
    }

    private IPlacementPattern createGradientNoisePattern(String displayName, JsonObject params) {
        double frequency = params.get("frequency").getAsDouble();
        int octaves = params.get("octaves").getAsInt();
        long seed = params.has("seed") ? params.get("seed").getAsLong() : System.currentTimeMillis();

        // Validate parameters
        if (frequency <= 0 || frequency > 1.0) {
            throw new IllegalArgumentException("Frequency must be 0-1");
        }
        if (octaves < 1 || octaves > 8) {
            throw new IllegalArgumentException("Octaves must be 1-8");
        }

        return new GradientNoisePattern(displayName, frequency, octaves, seed);
    }

    private IPlacementPattern createRandomPattern(String displayName, JsonObject params) {
        long seed = params.has("seed") ? params.get("seed").getAsLong() : System.currentTimeMillis();
        return new RandomPattern(displayName, seed);
    }

    private IPlacementPattern createScaledPattern(String displayName, JsonObject params) {
        String wrappedId = params.get("wraps").getAsString();
        int scale = params.get("scale").getAsInt();

        // Validate scale
        if (scale < 1 || scale > 16) {
            throw new IllegalArgumentException("Scale must be 1-16");
        }

        // Look up wrapped pattern
        IPlacementPattern basePattern = patterns.get(wrappedId);
        if (basePattern == null) {
            throw new IllegalArgumentException("Wrapped pattern not found: " + wrappedId);
        }

        return new ScaledPattern(basePattern, scale);
    }

    private IPlacementPattern createCompositePattern(String displayName, JsonObject params) {
        String aId = params.get("a").getAsString();
        String bId = params.get("b").getAsString();
        String mode = params.has("mode") ? params.get("mode").getAsString() : "overlay";
        long seed = params.has("seed") ? params.get("seed").getAsLong() : System.currentTimeMillis();

        // Look up component patterns
        IPlacementPattern patternA = patterns.get(aId);
        IPlacementPattern patternB = patterns.get(bId);

        if (patternA == null) {
            throw new IllegalArgumentException("Pattern A not found: " + aId);
        }
        if (patternB == null) {
            throw new IllegalArgumentException("Pattern B not found: " + bId);
        }

        // Parse blend mode to overlay influence (0-1)
        float influence = 0.5f; // Default 50/50 blend
        if (mode.matches("\\d+")) {
            // Numeric percentage
            influence = Float.parseFloat(mode) / 100.0f;
        }

        return new CompositePattern(displayName, patternA, patternB, influence, seed);
    }

    /**
     * Get a pattern by ID, or null if not found.
     */
    public IPlacementPattern getPattern(String id) {
        return patterns.get(id);
    }

    /**
     * Get all registered pattern IDs.
     */
    public String[] getPatternIds() {
        return patterns.keySet().toArray(new String[0]);
    }

    /**
     * Check if a pattern is registered.
     */
    public boolean hasPattern(String id) {
        return patterns.containsKey(id);
    }

    /**
     * Hot-reload patterns from disk (for development).
     */
    public void reload() {
        BetterBuildersWandsMod.logger.info("Reloading patterns...");
        loadPatterns();
    }
}
