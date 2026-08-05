package portablejim.bbw.core.pattern;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.world.BlockEvent;

import portablejim.bbw.core.items.ItemPatternWand;
import portablejim.bbw.network.PacketPlacePatternBlocks;
import portablejim.bbw.network.PacketPlacePatternBlocks.BlockPlacement;
import portablejim.bbw.shims.BasicPlayerShim;

/**
 * Server-side validator for pattern placement packets. Implements CLIENT_AUTHORITATIVE_PATTERN_SPEC v2.0.0, section 2.
 * 
 * Validates BOUNDS and RESOURCES only - does NOT recompute flood-fill or pattern shapes. This is the key distinction
 * from v1 hybrid model.
 */
public class PatternPlacementValidator {

    // Configuration constants from spec section 1.2
    public static final int MAX_BLOCKS_PER_PACKET = 1000;
    private static final int MAX_RANGE = 256; // Maximum reach distance
    private static final int MIN_Y = 0;
    private static final int MAX_Y = 255;

    // Rate limiting: 4 packets per second per player (conservative for GTNH)
    private static final long RATE_LIMIT_MS = 250; // 1000ms / 4 = 250ms between packets
    private static final Map<String, Long> lastPacketTime = new HashMap<>();

    /**
     * Validation result enum from spec section 2.1
     */
    public enum ValidationResult {

        OK("OK"),
        REJECT_PACKET_TOO_LARGE("Packet too large"),
        REJECT_RATE_LIMITED("Rate limited - please wait"),
        REJECT_PALETTE_INDEX_OOB("Invalid palette index"),
        REJECT_PALETTE_VERSION_MISMATCH("Palette changed - please try again"),
        REJECT_OUT_OF_RANGE("Placement out of range"),
        REJECT_DIMENSION_MISMATCH("Wrong dimension"),
        REJECT_Y_BOUND("Placement outside world height"),
        REJECT_INSUFFICIENT_RESOURCES("Insufficient resources");

        private final String message;

        ValidationResult(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }

    /**
     * Validate a placement packet according to spec section 2.2 check order. Fail-fast, cheapest checks first.
     */
    public ValidationResult validate(EntityPlayerMP player, ItemStack wand, PacketPlacePatternBlocks packet) {
        // Check 1: packet size limit (O(1))
        if (packet.getPlacements().size() > MAX_BLOCKS_PER_PACKET) {
            return ValidationResult.REJECT_PACKET_TOO_LARGE;
        }

        // Check 2: rate limiter (O(1))
        String playerKey = player.getUniqueID().toString();
        long now = System.currentTimeMillis();
        Long lastTime = lastPacketTime.get(playerKey);
        if (lastTime != null && (now - lastTime) < RATE_LIMIT_MS) {
            return ValidationResult.REJECT_RATE_LIMITED;
        }
        lastPacketTime.put(playerKey, now);

        // Check 3: palette version (O(1)) - TOCTOU protection
        short wandPaletteVersion = getPaletteVersion(wand);
        if (packet.getPaletteVersion() != wandPaletteVersion) {
            return ValidationResult.REJECT_PALETTE_VERSION_MISMATCH;
        }

        // Check 4: range check (O(1))
        double distSq = player.getDistanceSq(packet.getStartX(), packet.getStartY(), packet.getStartZ());
        if (distSq > MAX_RANGE * MAX_RANGE) {
            return ValidationResult.REJECT_OUT_OF_RANGE;
        }

        // Check 5: dimension check (O(1))
        if (player.dimension != packet.getDimensionId()) {
            return ValidationResult.REJECT_DIMENSION_MISMATCH;
        }

        // Check 6: per-placement validation (O(n))
        PatternPalette palette = ((ItemPatternWand) wand.getItem()).getPalette(wand);
        PaletteEntry[] entries = palette.getEntries();

        for (BlockPlacement placement : packet.getPlacements()) {
            // Validate palette index bounds
            int idx = placement.paletteIdx & 0xFF; // Convert signed byte to unsigned
            if (idx < 0 || idx >= entries.length || entries[idx] == null || entries[idx].isGap) {
                return ValidationResult.REJECT_PALETTE_INDEX_OOB;
            }

            // Validate Y bounds
            int worldY = packet.getStartY() + placement.dy;
            if (worldY < MIN_Y || worldY > MAX_Y) {
                return ValidationResult.REJECT_Y_BOUND;
            }
        }

        // Check 7: inventory check for non-creative (O(n))
        if (!player.capabilities.isCreativeMode) {
            ValidationResult inventoryCheck = validateInventory(player, wand, packet, entries);
            if (inventoryCheck != ValidationResult.OK) {
                return inventoryCheck;
            }
        }

        return ValidationResult.OK;
    }

    /**
     * Validate that player has sufficient inventory for all placements.
     */
    private ValidationResult validateInventory(EntityPlayerMP player, ItemStack wand, PacketPlacePatternBlocks packet,
            PaletteEntry[] entries) {
        // Count required items per palette index
        Map<Integer, Integer> requiredCounts = new HashMap<>();
        for (BlockPlacement placement : packet.getPlacements()) {
            int idx = placement.paletteIdx & 0xFF;
            requiredCounts.put(idx, requiredCounts.getOrDefault(idx, 0) + 1);
        }

        // Check inventory for each required block type
        BasicPlayerShim playerShim = new BasicPlayerShim(player);
        for (Map.Entry<Integer, Integer> entry : requiredCounts.entrySet()) {
            int paletteIdx = entry.getKey();
            int required = entry.getValue();

            PaletteEntry paletteEntry = entries[paletteIdx];
            ItemStack needItem = getItemForBlock(paletteEntry.block, paletteEntry.meta);

            if (needItem != null) {
                int available = playerShim.countItems(needItem, false);
                if (available < required) {
                    return ValidationResult.REJECT_INSUFFICIENT_RESOURCES;
                }
            }
        }

        return ValidationResult.OK;
    }

    /**
     * Execute placement after validation passes. Implements spec section 2.3 - routes every placement through Forge
     * BlockEvent.PlaceEvent.
     */
    public int placeBlocks(EntityPlayerMP player, ItemStack wand, PacketPlacePatternBlocks packet) {
        World world = player.worldObj;
        PatternPalette palette = ((ItemPatternWand) wand.getItem()).getPalette(wand);
        PaletteEntry[] entries = palette.getEntries();
        BasicPlayerShim playerShim = new BasicPlayerShim(player);

        int placedCount = 0;
        Map<Integer, Integer> consumedByIdx = new HashMap<>();

        // Place each block
        for (BlockPlacement placement : packet.getPlacements()) {
            int worldX = packet.getStartX() + placement.dx;
            int worldY = packet.getStartY() + placement.dy;
            int worldZ = packet.getStartZ() + placement.dz;

            int idx = placement.paletteIdx & 0xFF;
            PaletteEntry entry = entries[idx];

            // Get the block state to place
            Block blockToPlace = entry.block;
            int metaToPlace = entry.meta;

            // Create placement event for protection mod compatibility
            Block existingBlock = world.getBlock(worldX, worldY, worldZ);
            int existingMeta = world.getBlockMetadata(worldX, worldY, worldZ);

            BlockSnapshot snapshot = new BlockSnapshot(world, worldX, worldY, worldZ, blockToPlace, metaToPlace);
            BlockEvent.PlaceEvent event = new BlockEvent.PlaceEvent(
                    snapshot,
                    world.getBlock(worldX, worldY, worldZ),
                    player);

            // Post to Forge event bus (allows protection mods to cancel)
            MinecraftForge.EVENT_BUS.post(event);

            if (event.isCanceled()) {
                continue; // Protection mod denied this placement
            }

            // Place the block (flag 3 = update clients + trigger block updates, but we'll batch neighbor notify)
            boolean success = world.setBlock(worldX, worldY, worldZ, blockToPlace, metaToPlace, 2);

            if (success) {
                placedCount++;
                consumedByIdx.put(idx, consumedByIdx.getOrDefault(idx, 0) + 1);
            }
        }

        // Batch neighbor updates (spec section 2.4 - TPS optimization for GTNH)
        if (placedCount > 0) {
            batchNotifyNeighbors(world, packet);
        }

        // Consume inventory and wand durability for non-creative
        if (!player.capabilities.isCreativeMode && placedCount > 0) {
            consumeInventory(playerShim, entries, consumedByIdx);

            // Consume wand durability
            ItemPatternWand wandItem = (ItemPatternWand) wand.getItem();
            for (int i = 0; i < placedCount; i++) {
                wandItem.getWand().placeBlock(wand, player);
            }
        }

        return placedCount;
    }

    /**
     * Batch neighbor notification and lighting updates over bounding box. Spec section 2.4 - prevents per-block TPS lag
     * on GTNH servers.
     */
    private void batchNotifyNeighbors(World world, PacketPlacePatternBlocks packet) {
        if (packet.getPlacements().isEmpty()) {
            return;
        }

        // Calculate bounding box
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;

        for (BlockPlacement placement : packet.getPlacements()) {
            int x = packet.getStartX() + placement.dx;
            int y = packet.getStartY() + placement.dy;
            int z = packet.getStartZ() + placement.dz;

            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }

        // Notify neighbors for the entire region
        world.markBlockRangeForRenderUpdate(minX, minY, minZ, maxX, maxY, maxZ);

        // Trigger lighting recalculation
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    world.func_147451_t(x, y, z); // markBlockForUpdate
                }
            }
        }
    }

    /**
     * Consume items from player inventory based on what was actually placed.
     */
    private void consumeInventory(BasicPlayerShim playerShim, PaletteEntry[] entries,
            Map<Integer, Integer> consumedByIdx) {
        for (Map.Entry<Integer, Integer> entry : consumedByIdx.entrySet()) {
            int paletteIdx = entry.getKey();
            int count = entry.getValue();

            PaletteEntry paletteEntry = entries[paletteIdx];
            ItemStack needItem = getItemForBlock(paletteEntry.block, paletteEntry.meta);

            if (needItem != null) {
                for (int i = 0; i < count; i++) {
                    playerShim.useItem(needItem, false);
                }
            }
        }
    }

    /**
     * Get the ItemStack needed to place a block.
     */
    private ItemStack getItemForBlock(Block block, int meta) {
        try {
            net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(block);
            if (item != null) {
                return new ItemStack(item, 1, meta);
            }
        } catch (Exception e) {
            // Block doesn't have a placeable item
        }
        return null;
    }

    /**
     * Get the palette version from wand NBT.
     */
    private short getPaletteVersion(ItemStack wand) {
        if (wand.hasTagCompound() && wand.getTagCompound().hasKey("bbw")) {
            net.minecraft.nbt.NBTTagCompound bbwTag = wand.getTagCompound().getCompoundTag("bbw");
            if (bbwTag.hasKey("paletteVersion")) {
                return bbwTag.getShort("paletteVersion");
            }
        }
        return 0; // Default version
    }
}
