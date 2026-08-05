package portablejim.bbw.core.pattern;

import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidBlock;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import portablejim.bbw.basics.EnumFluidLock;
import portablejim.bbw.basics.EnumLock;
import portablejim.bbw.basics.Point3d;
import portablejim.bbw.core.BlockItemResolver;
import portablejim.bbw.core.PlaneExpansion;
import portablejim.bbw.core.wands.IWand;
import portablejim.bbw.shims.IPlayerShim;
import portablejim.bbw.shims.IWorldShim;

/**
 * Worker for pattern-based wand placement. Similar to WandWorker but uses PatternPalette for multi-block matching and
 * IPlacementPattern for determining what to place at each position.
 * 
 * CLIENT-ONLY (spec v2.0.0, section 3.1): Pattern calculation happens on client, server never calls this.
 */
@SideOnly(Side.CLIENT)
public class PatternWandWorker {

    private final IWand wand;
    private final IPlayerShim player;
    private final IWorldShim world;
    private final IPlacementPattern pattern;
    private final PatternPalette palette;
    private final BlockItemResolver itemResolver;

    private final HashSet<Point3d> allCandidates = new HashSet<>();

    private int uOffset = 0;
    private int vOffset = 0;

    public PatternWandWorker(IWand wand, IPlayerShim player, IWorldShim world, IPlacementPattern pattern,
            PatternPalette palette) {
        this.wand = wand;
        this.player = player;
        this.world = world;
        this.pattern = pattern;
        this.palette = palette;
        this.itemResolver = new BlockItemResolver(world, player);
    }

    /**
     * Set the noise offset based on noise mode. FIXED: offset = (0, 0) - pattern aligned to placement origin WORLD:
     * offset = world coordinates of start position RANDOM: offset = random value
     * 
     * WORLD SEED SYNC (spec section 3.2, section 7 open item #1): For EnumNoiseMode.WORLD, this assumes world.getSeed()
     * is synced between client and server. In vanilla Minecraft and Forge, this is guaranteed - the client world
     * receives seed from server during world initialization. If using a modded server that doesn't sync seed, WORLD
     * mode patterns may produce different results client vs server (but server doesn't recompute patterns anyway in
     * v2.0.0).
     */
    public void setNoiseOffset(portablejim.bbw.basics.EnumNoiseMode noiseMode, Point3d startPos, long worldSeed) {
        switch (noiseMode) {
            case FIXED:
                uOffset = 0;
                vOffset = 0;
                break;
            case WORLD:
                uOffset = startPos.x;
                vOffset = startPos.z;
                break;
            case RANDOM:
                java.util.Random random = new java.util.Random(worldSeed ^ startPos.x ^ ((long) startPos.z << 32));
                uOffset = random.nextInt(10000) - 5000;
                vOffset = random.nextInt(10000) - 5000;
                break;
        }
    }

    /**
     * Check if flood-fill should continue at this candidate. Uses PatternPalette.matches() instead of single-block
     * equality.
     */
    private boolean shouldContinuePattern(Point3d currentCandidate, Block supportBlock, int supportMeta,
            AxisAlignedBB blockBB, EnumFluidLock fluidLock) {

        // Check if position is replaceable
        if (!world.blockIsAir(currentCandidate)) {
            Block currentBlock = world.getBlock(currentCandidate);
            if (!(fluidLock == EnumFluidLock.IGNORE
                    && (currentBlock instanceof IFluidBlock || currentBlock instanceof BlockLiquid))) {
                return false;
            }
        }

        // Check height limit
        if (currentCandidate.y >= 255 || currentCandidate.y < 0) {
            return false;
        }

        // Check if supporting block is in the palette
        if (!palette.matches(supportBlock, supportMeta)) {
            return false;
        }

        // Check for entities in the way
        if (blockBB != null && world.entitiesInBox(blockBB)) {
            return false;
        }

        return true;
    }

    /**
     * Get the pattern-based block position list. Returns a map of positions to palette entries (including gaps).
     */
    public LinkedHashMap<Point3d, PaletteEntry> getPatternBlockPositionList(Point3d blockLookedAt,
            ForgeDirection placeDirection, int maxBlocks, EnumLock directionLock, EnumLock faceLock,
            EnumFluidLock fluidLock) {

        Deque<PlaneCandidate> candidates = new LinkedList<>();
        LinkedHashMap<Point3d, PaletteEntry> toPlace = new LinkedHashMap<>();

        Block targetBlock = world.getBlock(blockLookedAt);
        int targetMetadata = world.getMetadata(blockLookedAt);
        Point3d startingPoint = blockLookedAt.move(placeDirection);

        // Check if we should even start (direction/face lock validation)
        if (shouldStartPlacement(placeDirection, directionLock, faceLock)) {
            candidates.add(new PlaneCandidate(startingPoint, 0, 0));
        }

        AxisAlignedBB blockBB = targetBlock
                .getCollisionBoundingBoxFromPool(world.getWorld(), blockLookedAt.x, blockLookedAt.y, blockLookedAt.z);

        long worldSeed = world.getWorld() != null ? world.getWorld().getSeed() : 0L;

        while (!candidates.isEmpty() && toPlace.size() < maxBlocks) {
            PlaneCandidate currentCandidate = candidates.removeFirst();
            Point3d currentPos = currentCandidate.position;

            // Get the supporting block (one step back in place direction)
            Point3d supportingPoint = currentPos.move(placeDirection.getOpposite());
            Block candidateSupportingBlock = world.getBlock(supportingPoint);
            int candidateSupportingMeta = world.getMetadata(supportingPoint);

            // Calculate bounding box for entity check
            AxisAlignedBB candidateBB = blockBB;
            if (candidateBB != null) {
                candidateBB = candidateBB.copy().offset(
                        currentPos.x - blockLookedAt.x,
                        currentPos.y - blockLookedAt.y,
                        currentPos.z - blockLookedAt.z);
            }

            // Check if we should continue at this position
            if (shouldContinuePattern(
                    currentPos,
                    candidateSupportingBlock,
                    candidateSupportingMeta,
                    candidateBB,
                    fluidLock) && allCandidates.add(currentPos)) {

                // Sample the pattern to see what should be placed here
                // Apply noise offset based on noise mode
                PaletteEntry entry = pattern
                        .sample(currentCandidate.u + uOffset, currentCandidate.v + vOffset, palette, worldSeed);

                // Add to placement list (even if it's a gap, for traversal continuity)
                toPlace.put(currentPos, entry);

                // Enqueue neighbors for expansion
                PlaneExpansion.enqueueNeighbors(candidates, currentCandidate, placeDirection, directionLock, faceLock);
            }
        }

        return toPlace;
    }

    /**
     * Check if placement should start based on direction/face locks. Ported from WandWorker's initial condition check.
     */
    private boolean shouldStartPlacement(ForgeDirection placeDirection, EnumLock directionLock, EnumLock faceLock) {
        return ((directionLock != EnumLock.HORIZONTAL && directionLock != EnumLock.VERTICAL)
                || (placeDirection != ForgeDirection.UP && placeDirection != ForgeDirection.DOWN))
                && (directionLock != EnumLock.NORTHSOUTH
                        || (placeDirection != ForgeDirection.NORTH && placeDirection != ForgeDirection.SOUTH))
                && (directionLock != EnumLock.EASTWEST
                        || (placeDirection != ForgeDirection.EAST && placeDirection != ForgeDirection.WEST));
    }

    /**
     * Place the blocks from a pattern block position list. Skips gaps and handles inventory management.
     * 
     * @return List of actually placed block positions
     */
    public ArrayList<Point3d> placePatternBlocks(ItemStack wandItem, LinkedHashMap<Point3d, PaletteEntry> blockPosMap,
            Point3d originalBlock, IPlayerShim playerShim, int side, float hitX, float hitY, float hitZ) {

        ArrayList<Point3d> placedBlocks = new ArrayList<>();
        boolean isCreative = playerShim.isCreative();

        // Process each position
        for (Map.Entry<Point3d, PaletteEntry> mapEntry : blockPosMap.entrySet()) {
            Point3d blockPos = mapEntry.getKey();
            PaletteEntry entry = mapEntry.getValue();

            // Skip gaps
            if (entry.isGap) {
                continue;
            }

            // Resolve the item needed for this block
            ItemStack needItem = itemResolver.resolveItemForBlock(entry.block, entry.meta);
            if (needItem == null) {
                continue; // Block is blacklisted or unavailable
            }

            // Check inventory (unless creative)
            if (!isCreative) {
                int available = playerShim.countItems(needItem, false);
                if (available <= 0) {
                    continue; // Not enough items
                }
            }

            // Try to place the block
            ForgeDirection dir = ForgeDirection.getOrientation(side);
            int clickX = blockPos.x - dir.offsetX;
            int clickY = blockPos.y - dir.offsetY;
            int clickZ = blockPos.z - dir.offsetZ;

            boolean success = needItem.tryPlaceItemIntoWorld(
                    playerShim.getPlayer(),
                    world.getWorld(),
                    clickX,
                    clickY,
                    clickZ,
                    side,
                    hitX,
                    hitY,
                    hitZ);

            if (success) {
                placedBlocks.add(blockPos);

                if (!isCreative) {
                    // Consume item and durability
                    playerShim.useItem(needItem, false);
                    wand.placeBlock(wandItem, playerShim.getPlayer());
                }
            }
        }

        return placedBlocks;
    }

    /**
     * Get a preview list (only non-gap entries) for highlighting.
     */
    public LinkedList<Point3d> getPreviewPositions(LinkedHashMap<Point3d, PaletteEntry> blockPosMap) {
        LinkedList<Point3d> preview = new LinkedList<>();
        for (Map.Entry<Point3d, PaletteEntry> entry : blockPosMap.entrySet()) {
            if (!entry.getValue().isGap) {
                preview.add(entry.getKey());
            }
        }
        return preview;
    }
}
