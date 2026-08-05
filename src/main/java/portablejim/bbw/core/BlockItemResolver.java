package portablejim.bbw.core;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Optional;
import portablejim.bbw.BetterBuildersWandsMod;
import portablejim.bbw.basics.Point3d;
import portablejim.bbw.core.conversion.CustomMapping;
import portablejim.bbw.shims.IPlayerShim;
import portablejim.bbw.shims.IWorldShim;
import xonin.backhand.api.core.BackhandUtils;

/**
 * Helper class for block-to-item resolution. Extracted from WandWorker to be shared with PatternWandWorker.
 * 
 * Handles: - Backhand mod integration (offhand block detection) - Custom block mappings - Hard/soft blacklists - Silk
 * touch drops - Normal block drops
 */
public class BlockItemResolver {

    private final IWorldShim world;
    private final IPlayerShim player;

    public BlockItemResolver(IWorldShim world, IPlayerShim player) {
        this.world = world;
        this.player = player;
    }

    /**
     * Get the proper ItemStack to use for placing a block at the given position. Checks backhand, custom mappings,
     * blacklists, and player inventory.
     * 
     * @param blockPos The position of the block to resolve
     * @return The ItemStack to use, or null if the block is blacklisted or unavailable
     */
    public ItemStack getProperItemStack(Point3d blockPos) {
        Block block = world.getBlock(blockPos);
        int meta = world.getMetadata(blockPos);

        boolean usedBackhand = false;

        if (Loader.isModLoaded("backhand")) {
            ItemStack itemStack = getProperItemStackBackhand(player);
            if (itemStack != null && itemStack.getItem() instanceof ItemBlock) {
                ItemBlock ib = (ItemBlock) itemStack.getItem();
                Block offhandBlock = ib.field_150939_a;
                if (offhandBlock != null && offhandBlock != Blocks.air) {
                    block = offhandBlock;
                    meta = itemStack.getItemDamage();
                    usedBackhand = true;
                }
            }
        }

        if (!usedBackhand) {
            CustomMapping customMapping = BetterBuildersWandsMod.instance.mappingManager.getMapping(block, meta);
            if (customMapping != null) {
                return customMapping.getItems(world, blockPos);
            }
        }

        String blockString = String.format("%s/%s", Block.blockRegistry.getNameForObject(block), meta);
        if (!BetterBuildersWandsMod.instance.configValues.HARD_BLACKLIST_SET.contains(blockString)) {
            ItemStack exactItemstack = new ItemStack(block, 1, meta);
            if (Item.getItemFromBlock(block) != null && player.countItems(exactItemstack, false) > 0) {
                return exactItemstack;
            }
            return getEquivalentItemStack(blockPos);
        }
        return null;
    }

    @Optional.Method(modid = "backhand")
    public static ItemStack getProperItemStackBackhand(IPlayerShim player) {
        return BackhandUtils.getOffhandItem(player.getPlayer());
    }

    /**
     * Get an equivalent ItemStack for the block (e.g., silk touch or drop).
     * 
     * @param blockPos The position of the block
     * @return The equivalent ItemStack, or null if none available
     */
    public ItemStack getEquivalentItemStack(Point3d blockPos) {
        Block block = world.getBlock(blockPos);
        int meta = world.getMetadata(blockPos);
        ItemStack stack = null;
        String blockString = String.format("%s/%s", Block.blockRegistry.getNameForObject(block), meta);

        if (block.canSilkHarvest(world.getWorld(), player.getPlayer(), blockPos.x, blockPos.y, blockPos.z, meta)) {
            stack = BetterBuildersWandsMod.instance.blockCache.getStackedBlock(world, blockPos);
        } else if (!BetterBuildersWandsMod.instance.configValues.SOFT_BLACKLIST_SET.contains(blockString)) {
            Item dropped = block.getItemDropped(meta, new Random(), 0);
            if (dropped != null) {
                stack = new ItemStack(dropped, block.quantityDropped(meta, 0, new Random()), block.damageDropped(meta));
            }
        }

        return stack;
    }

    /**
     * Resolve an ItemStack for a specific block and metadata. This is used by PatternWandWorker to resolve palette
     * entries.
     * 
     * @param block The block type
     * @param meta  The metadata value
     * @return The ItemStack needed, or null if unavailable
     */
    public ItemStack resolveItemForBlock(Block block, int meta) {
        // Check custom mappings
        CustomMapping customMapping = BetterBuildersWandsMod.instance.mappingManager.getMapping(block, meta);
        if (customMapping != null) {
            // For custom mappings, we need a position - use a dummy one
            // This is a limitation of the current API
            Point3d dummyPos = player.getPlayerPosition();
            return customMapping.getItems(world, dummyPos);
        }

        String blockString = String.format("%s/%s", Block.blockRegistry.getNameForObject(block), meta);
        if (!BetterBuildersWandsMod.instance.configValues.HARD_BLACKLIST_SET.contains(blockString)) {
            ItemStack exactItemstack = new ItemStack(block, 1, meta);
            if (Item.getItemFromBlock(block) != null) {
                return exactItemstack;
            }
        }

        return null;
    }
}
