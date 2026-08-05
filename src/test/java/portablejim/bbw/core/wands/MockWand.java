package portablejim.bbw.core.wands;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/**
 * Mock wand implementation for testing without Minecraft runtime.
 */
public class MockWand implements IWand {

    private final int maxBlocks;

    public MockWand(int maxBlocks) {
        this.maxBlocks = maxBlocks;
    }

    @Override
    public int getMaxBlocks(ItemStack itemStack) {
        return maxBlocks;
    }

    @Override
    public boolean placeBlock(ItemStack itemStack, EntityLivingBase entityLivingBase) {
        // No-op for testing
        return true;
    }
}
