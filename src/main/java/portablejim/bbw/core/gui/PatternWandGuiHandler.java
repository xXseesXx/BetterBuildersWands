package portablejim.bbw.core.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;

/**
 * GUI handler for the pattern wand.
 */
public class PatternWandGuiHandler implements IGuiHandler {

    public static final int GUI_ID = 0;

    @Override
    public Object getServerGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        if (ID == GUI_ID) {
            ItemStack heldItem = player.getHeldItem();
            if (heldItem != null && heldItem.getItem() instanceof portablejim.bbw.core.items.IPatternWandItem) {
                return new ContainerPatternWand(player.inventory, heldItem);
            }
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        if (ID == GUI_ID) {
            ItemStack heldItem = player.getHeldItem();
            if (heldItem != null && heldItem.getItem() instanceof portablejim.bbw.core.items.IPatternWandItem) {
                return new GuiPatternWand(player.inventory, heldItem);
            }
        }
        return null;
    }
}
