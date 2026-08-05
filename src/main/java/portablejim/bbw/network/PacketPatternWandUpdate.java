package portablejim.bbw.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import portablejim.bbw.core.items.IPatternWandItem;
import portablejim.bbw.core.items.ItemPatternWand;

/**
 * Packet to sync pattern wand changes (pattern cycle or scale adjustment) from client to server.
 */
public class PacketPatternWandUpdate implements IMessage {

    public static final byte ACTION_CYCLE_NEXT = 0;
    public static final byte ACTION_CYCLE_PREV = 1;
    public static final byte ACTION_SCALE_UP = 2;
    public static final byte ACTION_SCALE_DOWN = 3;
    public static final byte ACTION_NOISE_MODE = 4;

    private byte action;

    public PacketPatternWandUpdate() {}

    public PacketPatternWandUpdate(byte action) {
        this.action = action;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeByte(action);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        action = buffer.readByte();
    }

    public static class Handler extends GenericHandler<PacketPatternWandUpdate> {

        @Override
        public void processMessage(PacketPatternWandUpdate message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            ItemStack heldItem = player.getCurrentEquippedItem();

            if (heldItem != null && heldItem.getItem() instanceof IPatternWandItem) {
                IPatternWandItem wandItem = (IPatternWandItem) heldItem.getItem();

                switch (message.action) {
                    case ACTION_CYCLE_NEXT:
                        wandItem.cyclePattern(heldItem, true);
                        break;
                    case ACTION_CYCLE_PREV:
                        wandItem.cyclePattern(heldItem, false);
                        break;
                    case ACTION_SCALE_UP:
                        if (wandItem instanceof ItemPatternWand) {
                            ((ItemPatternWand) wandItem).adjustScale(heldItem, player, 1);
                        }
                        break;
                    case ACTION_SCALE_DOWN:
                        if (wandItem instanceof ItemPatternWand) {
                            ((ItemPatternWand) wandItem).adjustScale(heldItem, player, -1);
                        }
                        break;
                    case ACTION_NOISE_MODE:
                        if (wandItem instanceof ItemPatternWand) {
                            ((ItemPatternWand) wandItem).cycleNoiseMode(heldItem);
                        }
                        break;
                }
            }
        }
    }
}
