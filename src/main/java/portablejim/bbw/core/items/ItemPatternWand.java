package portablejim.bbw.core.items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import portablejim.bbw.BetterBuildersWandsMod;
import portablejim.bbw.basics.EnumFluidLock;
import portablejim.bbw.basics.EnumLock;
import portablejim.bbw.basics.EnumNoiseMode;
import portablejim.bbw.basics.Point3d;
import portablejim.bbw.core.pattern.GradientNoisePattern;
import portablejim.bbw.core.pattern.GridPattern;
import portablejim.bbw.core.pattern.IPlacementPattern;
import portablejim.bbw.core.pattern.NoisePattern;
import portablejim.bbw.core.pattern.PaletteEntry;
import portablejim.bbw.core.pattern.PatternPalette;
import portablejim.bbw.core.pattern.PatternWandWorker;
import portablejim.bbw.core.pattern.RandomPattern;
import portablejim.bbw.core.pattern.ScaledPattern;
import portablejim.bbw.core.wands.IWand;
import portablejim.bbw.shims.BasicPlayerShim;
import portablejim.bbw.shims.BasicWorldShim;
import portablejim.bbw.shims.CreativePlayerShim;
import portablejim.bbw.shims.IPlayerShim;
import portablejim.bbw.shims.IWorldShim;

/**
 * Pattern wand item implementation. Places multi-block patterns using palette-based flood-fill.
 */
public class ItemPatternWand extends Item implements IPatternWandItem {

    private final IWand wand;
    // Hardcoded fallback patterns (for safety if registry fails or is empty)
    private final Map<String, PatternWithPalette> hardcodedPatterns = new HashMap<>();
    private String defaultPatternId = "checkerboard";

    /**
     * Get pattern from registry first, then fall back to hardcoded.
     */
    private IPlacementPattern getPatternFromRegistry(String id) {
        if (BetterBuildersWandsMod.patternRegistry != null) {
            IPlacementPattern pattern = BetterBuildersWandsMod.patternRegistry.getPattern(id);
            if (pattern != null) {
                return pattern;
            }
        }
        return null;
    }

    /**
     * Get all available pattern IDs from both registry and hardcoded sources.
     */
    private String[] getAllPatternIds() {
        if (BetterBuildersWandsMod.patternRegistry != null) {
            return BetterBuildersWandsMod.patternRegistry.getPatternIds();
        }
        // Fallback to hardcoded patterns only
        return hardcodedPatterns.keySet().toArray(new String[0]);
    }

    /**
     * Helper class to bundle pattern and palette together.
     */
    private static class PatternWithPalette {

        final IPlacementPattern pattern;
        final PatternPalette palette;

        PatternWithPalette(IPlacementPattern pattern, PatternPalette palette) {
            this.pattern = pattern;
            this.palette = palette;
        }
    }

    public ItemPatternWand(IWand wand) {
        super();
        this.wand = wand;
        this.setCreativeTab(CreativeTabs.tabTools);
        this.setMaxStackSize(1);
        this.setUnlocalizedName("wandPatternUnbreakable");

        // Register hardcoded test patterns
        registerTestPatterns();
    }

    /**
     * Register some test patterns. These patterns use palette indices that work with any palette configuration.
     */
    private void registerTestPatterns() {
        // Simple 2x2 checkerboard pattern - uses first 2 palette slots
        PaletteEntry[] checkerPalette = { PaletteEntry.GAP, PaletteEntry.GAP }; // Placeholder, actual palette comes
                                                                                // from GUI
        int[] checkerCells = { 0, 1, 1, 0 };
        GridPattern checkerPattern = new GridPattern("Checkerboard", 2, 2, checkerCells);
        hardcodedPatterns.put("checkerboard", new PatternWithPalette(checkerPattern, new PatternPalette(checkerPalette)));

        // Horizontal stripes - alternates between slot 0 and 1
        int[] stripeCells = { 0, 0, 1, 1 };
        GridPattern stripePattern = new GridPattern("Stripes", 2, 2, stripeCells);
        hardcodedPatterns.put("stripes", new PatternWithPalette(stripePattern, new PatternPalette(checkerPalette)));

        // 3x3 grid - uses first 2 slots in a frame pattern
        int[] frameCells = { 0, 0, 0, 0, 1, 0, 0, 0, 0 };
        GridPattern framePattern = new GridPattern("Frame", 3, 3, frameCells);
        hardcodedPatterns.put("frame", new PatternWithPalette(framePattern, new PatternPalette(checkerPalette)));

        // Diagonal pattern
        int[] diagonalCells = { 0, 1, 0, 1, 0, 1, 0, 1, 0 };
        GridPattern diagonalPattern = new GridPattern("Diagonal", 3, 3, diagonalCells);
        hardcodedPatterns.put("diagonal", new PatternWithPalette(diagonalPattern, new PatternPalette(checkerPalette)));

        // TRUE RANDOM - Each block position gets a weighted random selection
        RandomPattern randomPattern = new RandomPattern("Random", 42069L);
        hardcodedPatterns.put("random", new PatternWithPalette(randomPattern, new PatternPalette(checkerPalette)));

        // FINE NOISE - High frequency noise for speckled appearance
        NoisePattern fineNoisePattern = new NoisePattern("Fine Noise", 0.25, 3, 54321L);
        hardcodedPatterns.put("fine_noise", new PatternWithPalette(fineNoisePattern, new PatternPalette(checkerPalette)));

        // MEDIUM NOISE - Balanced noise pattern
        NoisePattern mediumNoisePattern = new NoisePattern("Medium Noise", 0.15, 2, 12345L);
        hardcodedPatterns.put("medium_noise", new PatternWithPalette(mediumNoisePattern, new PatternPalette(checkerPalette)));

        // TERRAIN - Large smooth gradients like terrain generation
        GradientNoisePattern terrainPattern = new GradientNoisePattern("Terrain", 0.05, 3, 98765L);
        hardcodedPatterns.put("terrain", new PatternWithPalette(terrainPattern, new PatternPalette(checkerPalette)));

        // ROUGH TERRAIN - More varied terrain-like pattern
        GradientNoisePattern roughTerrainPattern = new GradientNoisePattern("Rough Terrain", 0.08, 4, 11111L);
        hardcodedPatterns.put("rough_terrain", new PatternWithPalette(roughTerrainPattern, new PatternPalette(checkerPalette)));

        // LAYERS - Very low frequency for large horizontal layers
        GradientNoisePattern layersPattern = new GradientNoisePattern("Layers", 0.02, 2, 77777L);
        hardcodedPatterns.put("layers", new PatternWithPalette(layersPattern, new PatternPalette(checkerPalette)));

        // Set default
        defaultPatternId = "checkerboard";
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player) {
        // Open GUI on shift+right-click in air
        if (player.isSneaking()) {
            if (!world.isRemote) {
                player.openGui(
                        portablejim.bbw.BetterBuildersWandsMod.instance,
                        portablejim.bbw.core.gui.PatternWandGuiHandler.GUI_ID,
                        world,
                        (int) player.posX,
                        (int) player.posY,
                        (int) player.posZ);
            }
            return itemStack;
        }
        return super.onItemRightClick(itemStack, world, player);
    }

    /**
     * Handle mouse wheel scrolling for pattern cycling. Called when player scrolls while sneaking and holding pattern
     * wand.
     */
    public void onScroll(ItemStack itemStack, EntityPlayer player, boolean forward) {
        cyclePattern(itemStack, forward);

        // Send chat message showing new pattern
        if (!player.worldObj.isRemote) {
            IPlacementPattern pattern = getPattern(itemStack);
            player.addChatMessage(new net.minecraft.util.ChatComponentText("§bPattern: §f" + pattern.getName()));
        }
    }

    @Override
    public boolean onItemUse(ItemStack itemstack, EntityPlayer player, World world, int x, int y, int z, int side,
            float hitX, float hitY, float hitZ) {
        // Open GUI on shift+right-click on block
        if (player.isSneaking()) {
            if (!world.isRemote) {
                player.openGui(
                        portablejim.bbw.BetterBuildersWandsMod.instance,
                        portablejim.bbw.core.gui.PatternWandGuiHandler.GUI_ID,
                        world,
                        (int) player.posX,
                        (int) player.posY,
                        (int) player.posZ);
            }
            return true;
        }

        if (wand == null || itemstack == null) {
            return false;
        }

        // CLIENT-AUTHORITATIVE MODEL (spec v2.0.0, section 0)
        // Client calculates pattern, server validates bounds/resources only
        if (world.isRemote) {
            // Client-side: calculate pattern and send packet
            calculateAndSendPattern(itemstack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        // Server does nothing here - placement is handled by PacketPlacePatternBlocks.Handler

        return true;
    }

    /**
     * Client-side pattern calculation and packet sending. Implements CLIENT_AUTHORITATIVE_PATTERN_SPEC v2.0.0, section
     * 1.4 (chunking if needed).
     */
    private void calculateAndSendPattern(ItemStack itemstack, EntityPlayer player, World world, int x, int y, int z,
            int side, float hitX, float hitY, float hitZ) {
        IPlayerShim playerShim = player.capabilities.isCreativeMode ? new CreativePlayerShim(player)
                : new BasicPlayerShim(player);
        IWorldShim worldShim = new BasicWorldShim(world);

        PatternWandWorker worker = new PatternWandWorker(
                wand,
                playerShim,
                worldShim,
                getPattern(itemstack),
                getPalette(itemstack));

        Point3d clickedPos = new Point3d(x, y, z);

        // Set noise offset based on noise mode
        worker.setNoiseOffset(getNoiseMode(itemstack), clickedPos, world.getSeed());

        // Get max blocks (limited by wand tier)
        int numBlocks = wand.getMaxBlocks(itemstack);

        // Get pattern placement plan
        LinkedHashMap<Point3d, PaletteEntry> blockPosMap = worker.getPatternBlockPositionList(
                clickedPos,
                ForgeDirection.getOrientation(side),
                numBlocks,
                getMode(itemstack),
                getFaceLock(itemstack),
                getFluidMode(itemstack));

        // Convert to wire protocol format
        Point3d startPos = new Point3d(x, y, z).move(ForgeDirection.getOrientation(side));
        List<portablejim.bbw.network.PacketPlacePatternBlocks.BlockPlacement> placements = new ArrayList<>();
        PatternPalette palette = getPalette(itemstack);

        for (Map.Entry<Point3d, PaletteEntry> entry : blockPosMap.entrySet()) {
            Point3d pos = entry.getKey();
            PaletteEntry paletteEntry = entry.getValue();

            // Skip gaps
            if (paletteEntry.isGap) {
                continue;
            }

            // Find palette index for this entry
            int paletteIdx = findPaletteIndex(palette, paletteEntry);
            if (paletteIdx < 0) {
                continue; // Entry not in palette (shouldn't happen)
            }

            // Calculate relative position
            int dx = pos.x - startPos.x;
            int dy = pos.y - startPos.y;
            int dz = pos.z - startPos.z;

            // Validate relative position fits in byte range
            if (dx < -128 || dx > 127 || dy < -128 || dy > 127 || dz < -128 || dz > 127) {
                continue; // Position out of byte range, skip
            }

            placements.add(
                    new portablejim.bbw.network.PacketPlacePatternBlocks.BlockPlacement(
                            (byte) dx,
                            (byte) dy,
                            (byte) dz,
                            (byte) paletteIdx));
        }

        // Chunk into packets if needed (spec section 1.4)
        int maxPerPacket = portablejim.bbw.core.pattern.PatternPlacementValidator.MAX_BLOCKS_PER_PACKET;
        short paletteVersion = getPaletteVersionShort(itemstack);

        for (int offset = 0; offset < placements.size(); offset += maxPerPacket) {
            int end = Math.min(offset + maxPerPacket, placements.size());
            List<portablejim.bbw.network.PacketPlacePatternBlocks.BlockPlacement> chunk = placements
                    .subList(offset, end);

            portablejim.bbw.network.PacketPlacePatternBlocks packet = new portablejim.bbw.network.PacketPlacePatternBlocks(
                    startPos.x,
                    startPos.y,
                    startPos.z,
                    (byte) side,
                    player.dimension,
                    paletteVersion,
                    chunk);

            BetterBuildersWandsMod.instance.networkWrapper.sendToServer(packet);
        }
    }

    /**
     * Find the index of a palette entry in the palette array.
     */
    private int findPaletteIndex(PatternPalette palette, PaletteEntry entry) {
        PaletteEntry[] entries = palette.getEntries();
        for (int i = 0; i < entries.length; i++) {
            if (entries[i] != null && entries[i].equals(entry)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Get palette version as short for packet.
     */
    private short getPaletteVersionShort(ItemStack wand) {
        if (wand.hasTagCompound() && wand.getTagCompound().hasKey("bbw")) {
            NBTTagCompound bbwTag = wand.getTagCompound().getCompoundTag("bbw");
            if (bbwTag.hasKey("paletteVersion")) {
                return bbwTag.getShort("paletteVersion");
            }
        }
        return 0;
    }

    @Override
    public IPlacementPattern getPattern(ItemStack wand) {
        String patternId = getPatternId(wand);

        // Try registry first
        IPlacementPattern pattern = getPatternFromRegistry(patternId);
        if (pattern != null) {
            // Apply scaling if set
            int scale = getPatternScale(wand);
            if (scale > 1) {
                return new ScaledPattern(pattern, scale);
            }
            return pattern;
        }

        // Fallback to hardcoded patterns
        PatternWithPalette pwp = hardcodedPatterns.get(patternId);
        IPlacementPattern basePattern = null;
        
        if (pwp != null) {
            basePattern = pwp.pattern;
        } else {
            // Try default pattern
            PatternWithPalette defaultPwp = hardcodedPatterns.get(defaultPatternId);
            if (defaultPwp != null) {
                basePattern = defaultPwp.pattern;
            }
        }

        // If still null, log error and return null (caller must handle)
        if (basePattern == null) {
            BetterBuildersWandsMod.logger.error("No pattern found for ID '" + patternId + "' and no default pattern available!");
            return null;
        }

        // Apply scaling if set
        int scale = getPatternScale(wand);
        if (scale > 1) {
            return new ScaledPattern(basePattern, scale);
        }

        return basePattern;
    }

    /**
     * Get the current pattern scale.
     */
    public int getPatternScale(ItemStack wand) {
        if (wand != null && wand.hasTagCompound()) {
            NBTTagCompound itemNBT = wand.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("patternScale", Constants.NBT.TAG_INT)) {
                    return Math.max(1, bbwNBT.getInteger("patternScale"));
                }
            }
        }
        return 1;
    }

    /**
     * Adjust the pattern scale.
     */
    public void adjustScale(ItemStack wand, EntityPlayer player, int delta) {
        int currentScale = getPatternScale(wand);
        int newScale = Math.max(1, Math.min(16, currentScale + delta)); // Limit 1-16

        if (newScale != currentScale) {
            NBTTagCompound itemNBT = wand.hasTagCompound() ? wand.getTagCompound() : new NBTTagCompound();
            NBTTagCompound bbwNBT = itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND) ? itemNBT.getCompoundTag("bbw")
                    : new NBTTagCompound();

            bbwNBT.setInteger("patternScale", newScale);
            itemNBT.setTag("bbw", bbwNBT);
            wand.setTagCompound(itemNBT);
        }
    }

    /**
     * Get the noise mode for this wand.
     */
    public EnumNoiseMode getNoiseMode(ItemStack wand) {
        if (wand != null && wand.hasTagCompound()) {
            NBTTagCompound itemNBT = wand.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("noiseMode", Constants.NBT.TAG_INT)) {
                    return EnumNoiseMode.fromId(bbwNBT.getInteger("noiseMode"));
                }
            }
        }
        return EnumNoiseMode.FIXED;
    }

    /**
     * Cycle to the next noise mode.
     */
    public void cycleNoiseMode(ItemStack wand) {
        EnumNoiseMode currentMode = getNoiseMode(wand);
        EnumNoiseMode newMode = currentMode.next();

        NBTTagCompound itemNBT = wand.hasTagCompound() ? wand.getTagCompound() : new NBTTagCompound();
        NBTTagCompound bbwNBT = itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND) ? itemNBT.getCompoundTag("bbw")
                : new NBTTagCompound();

        bbwNBT.setInteger("noiseMode", newMode.id);
        itemNBT.setTag("bbw", bbwNBT);
        wand.setTagCompound(itemNBT);
    }

    @Override
    public PatternPalette getPalette(ItemStack wand) {
        // First try to get palette from NBT
        if (wand != null && wand.hasTagCompound()) {
            NBTTagCompound itemNBT = wand.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("palette", Constants.NBT.TAG_LIST)) {
                    // Build palette from NBT
                    net.minecraft.nbt.NBTTagList paletteList = bbwNBT.getTagList("palette", Constants.NBT.TAG_COMPOUND);

                    PaletteEntry[] entries = new PaletteEntry[paletteList.tagCount()];

                    for (int i = 0; i < paletteList.tagCount(); i++) {
                        NBTTagCompound slotTag = paletteList.getCompoundTagAt(i);

                        // Parse our simplified format: {id: "...", Damage: #, Count: #}
                        if (slotTag.hasKey("id")) {
                            String itemName = slotTag.getString("id");
                            int damage = slotTag.hasKey("Damage") ? slotTag.getShort("Damage") : 0;
                            int count = slotTag.hasKey("Count") ? slotTag.getByte("Count") : 1;

                            // Get the item from registry
                            net.minecraft.item.Item item = (net.minecraft.item.Item) net.minecraft.item.Item.itemRegistry
                                    .getObject(itemName);

                            if (item != null) {
                                Block block = Block.getBlockFromItem(item);
                                if (block != null && block != Blocks.air) {
                                    // Use stacksize as weight
                                    entries[i] = new PaletteEntry(block, damage, (float) count);
                                } else {
                                    entries[i] = PaletteEntry.GAP;
                                }
                            } else {
                                entries[i] = PaletteEntry.GAP;
                            }
                        } else {
                            entries[i] = PaletteEntry.GAP;
                        }
                    }

                    return new PatternPalette(entries);
                }
            }
        }

        // If no custom palette, return a default empty palette
        PaletteEntry[] emptyPalette = new PaletteEntry[27];
        for (int i = 0; i < 27; i++) {
            emptyPalette[i] = PaletteEntry.GAP;
        }
        return new PatternPalette(emptyPalette);
    }

    @Override
    public String getPatternId(ItemStack wand) {
        if (wand != null && wand.hasTagCompound()) {
            NBTTagCompound itemNBT = wand.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("patternId", Constants.NBT.TAG_STRING)) {
                    return bbwNBT.getString("patternId");
                }
            }
        }
        return defaultPatternId;
    }

    @Override
    public void cyclePattern(ItemStack wand, boolean forward) {
        String currentId = getPatternId(wand);
        String[] patternIds = getAllPatternIds();

        // Guard against empty pattern array (prevents division by zero)
        if (patternIds.length == 0) {
            BetterBuildersWandsMod.logger.error("Cannot cycle patterns: no patterns available!");
            return;
        }

        int currentIndex = 0;
        for (int i = 0; i < patternIds.length; i++) {
            if (patternIds[i].equals(currentId)) {
                currentIndex = i;
                break;
            }
        }

        int nextIndex = forward ? (currentIndex + 1) % patternIds.length
                : (currentIndex - 1 + patternIds.length) % patternIds.length;

        String nextId = patternIds[nextIndex];

        // Save to NBT
        NBTTagCompound itemNBT = wand.hasTagCompound() ? wand.getTagCompound() : new NBTTagCompound();
        NBTTagCompound bbwNBT = itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND) ? itemNBT.getCompoundTag("bbw")
                : new NBTTagCompound();

        bbwNBT.setString("patternId", nextId);
        itemNBT.setTag("bbw", bbwNBT);
        wand.setTagCompound(itemNBT);
    }

    @Override
    public EnumLock getMode(ItemStack item) {
        if (item != null && item.hasTagCompound()) {
            NBTTagCompound itemNBT = item.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("mask", Constants.NBT.TAG_SHORT)) {
                    return EnumLock.fromMask(bbwNBT.getShort("mask"));
                }
            }
        }
        return EnumLock.NOLOCK;
    }

    @Override
    public void nextMode(ItemStack itemStack, EntityPlayer player) {
        EnumLock currentMode = getMode(itemStack);
        EnumLock newMode;

        switch (currentMode) {
            case NORTHSOUTH:
                newMode = EnumLock.VERTICAL;
                break;
            case VERTICAL:
                newMode = EnumLock.VERTICALEASTWEST;
                break;
            case VERTICALEASTWEST:
                newMode = EnumLock.EASTWEST;
                break;
            case EASTWEST:
                newMode = EnumLock.HORIZONTAL;
                break;
            case HORIZONTAL:
                newMode = EnumLock.VERTICALNORTHSOUTH;
                break;
            case VERTICALNORTHSOUTH:
                newMode = EnumLock.NOLOCK;
                break;
            default:
                newMode = EnumLock.NORTHSOUTH;
                break;
        }

        NBTTagCompound itemNBT = itemStack.hasTagCompound() ? itemStack.getTagCompound() : new NBTTagCompound();
        NBTTagCompound bbwNBT = itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND) ? itemNBT.getCompoundTag("bbw")
                : new NBTTagCompound();

        bbwNBT.setShort("mask", (short) newMode.mask);
        itemNBT.setTag("bbw", bbwNBT);
        itemStack.setTagCompound(itemNBT);
    }

    @Override
    public EnumFluidLock getFluidMode(ItemStack item) {
        if (item != null && item.hasTagCompound()) {
            NBTTagCompound itemNBT = item.getTagCompound();
            if (itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound bbwNBT = itemNBT.getCompoundTag("bbw");
                if (bbwNBT.hasKey("fluidmask", Constants.NBT.TAG_SHORT)) {
                    return EnumFluidLock.fromMask(bbwNBT.getShort("fluidmask"));
                }
            }
        }
        return EnumFluidLock.STOPAT;
    }

    @Override
    public void nextFluidMode(ItemStack itemStack, EntityPlayer player) {
        EnumFluidLock currentMode = getFluidMode(itemStack);
        EnumFluidLock newMode = currentMode == EnumFluidLock.STOPAT ? EnumFluidLock.IGNORE : EnumFluidLock.STOPAT;

        NBTTagCompound itemNBT = itemStack.hasTagCompound() ? itemStack.getTagCompound() : new NBTTagCompound();
        NBTTagCompound bbwNBT = itemNBT.hasKey("bbw", Constants.NBT.TAG_COMPOUND) ? itemNBT.getCompoundTag("bbw")
                : new NBTTagCompound();

        bbwNBT.setShort("fluidmask", (short) newMode.mask);
        itemNBT.setTag("bbw", bbwNBT);
        itemStack.setTagCompound(itemNBT);
    }

    @Override
    public IWand getWand() {
        return wand;
    }

    @Override
    public EnumLock getFaceLock(ItemStack itemStack) {
        // Pattern wands use the same lock for face
        return getMode(itemStack);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void addInformation(ItemStack itemstack, EntityPlayer player, List lines, boolean extraInfo) {
        // Show current pattern
        IPlacementPattern pattern = getPattern(itemstack);
        lines.add("§bPattern: §f" + pattern.getName());

        // Show pattern scale
        int scale = getPatternScale(itemstack);
        if (scale > 1) {
            lines.add("§bScale: §f×" + scale);
        }

        // Show noise mode
        EnumNoiseMode noiseMode = getNoiseMode(itemstack);
        lines.add("§bNoise Mode: §f" + noiseMode.name);

        // Show number of blocks in palette
        PatternPalette palette = getPalette(itemstack);
        int blockCount = palette.getNonGapCount();
        if (blockCount > 0) {
            lines.add("§bPalette: §f" + blockCount + (blockCount == 1 ? " block" : " blocks"));
        } else {
            lines.add("§7Palette: Empty (Shift+Right-click to configure)");
        }

        // Show mode
        EnumLock mode = getMode(itemstack);
        lines.add(
                StatCollector
                        .translateToLocal(BetterBuildersWandsMod.LANGID + ".hover.mode." + mode.name().toLowerCase()));

        // Show max blocks
        lines.add(
                StatCollector.translateToLocalFormatted(
                        BetterBuildersWandsMod.LANGID + ".hover.maxblocks",
                        wand.getMaxBlocks(itemstack)));
    }
}
