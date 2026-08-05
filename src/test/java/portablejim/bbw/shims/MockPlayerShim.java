package portablejim.bbw.shims;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import portablejim.bbw.basics.Point3d;

/**
 * Mock player implementation for testing without Minecraft runtime.
 */
public class MockPlayerShim implements IPlayerShim {

    private final Map<String, Integer> inventory = new HashMap<>();
    private boolean creative = false;
    private Point3d position = new Point3d(0, 0, 0);

    public void setItemCount(ItemStack itemStack, int count) {
        String key = getItemKey(itemStack);
        inventory.put(key, count);
    }

    public void setCreative(boolean creative) {
        this.creative = creative;
    }

    public void setPosition(Point3d position) {
        this.position = position;
    }

    private String getItemKey(ItemStack itemStack) {
        if (itemStack == null || itemStack.getItem() == null) {
            return "null";
        }
        return itemStack.getItem().getUnlocalizedName() + ":" + itemStack.getItemDamage();
    }

    @Override
    public int countItems(ItemStack itemStack, boolean isNBTSensitive) {
        String key = getItemKey(itemStack);
        return inventory.getOrDefault(key, 0);
    }

    @Override
    public int useItem(ItemStack itemStack, boolean isNBTSensitive) {
        if (creative) {
            return itemStack.stackSize;
        }
        int available = countItems(itemStack, isNBTSensitive);
        int used = Math.min(available, itemStack.stackSize);
        if (used > 0) {
            inventory.put(getItemKey(itemStack), available - used);
        }
        return used;
    }

    @Override
    public ItemStack getNextItem(Block block, int meta) {
        // Simple implementation for testing
        return null;
    }

    @Override
    public Point3d getPlayerPosition() {
        return position;
    }

    @Override
    public EntityPlayer getPlayer() {
        // For tests that don't need actual player access
        return null;
    }

    @Override
    public double getReach() {
        return 5.0;
    }

    @Override
    public boolean isCreative() {
        return creative;
    }
}
