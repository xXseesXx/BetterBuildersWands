package portablejim.bbw.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import portablejim.bbw.core.items.ItemPatternWand;
import portablejim.bbw.core.pattern.PatternPlacementValidator;

/**
 * Client->Server packet for client-authoritative pattern placement. Wire protocol from
 * CLIENT_AUTHORITATIVE_PATTERN_SPEC v2.0.0, section 1.
 * 
 * Client calculates pattern positions, server validates bounds/resources only (no flood-fill recomputation).
 */
public class PacketPlacePatternBlocks implements IMessage {

    // Packet header fields
    private int startX;
    private int startY;
    private int startZ;
    private byte side;
    private int dimensionId;
    private short paletteVersion;

    // Placement data
    private List<BlockPlacement> placements;

    /**
     * Single block placement record - 4 bytes per entry (dx, dy, dz, paletteIdx)
     */
    public static class BlockPlacement {

        public byte dx; // relative to startPos, -128..127
        public byte dy; // relative to startPos, -128..127
        public byte dz; // relative to startPos, -128..127
        public byte paletteIdx; // 0..26 (27-slot palette)

        public BlockPlacement() {}

        public BlockPlacement(byte dx, byte dy, byte dz, byte paletteIdx) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            this.paletteIdx = paletteIdx;
        }
    }

    // Required by FML
    public PacketPlacePatternBlocks() {
        this.placements = new ArrayList<>();
    }

    public PacketPlacePatternBlocks(int startX, int startY, int startZ, byte side, int dimensionId,
            short paletteVersion, List<BlockPlacement> placements) {
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.side = side;
        this.dimensionId = dimensionId;
        this.paletteVersion = paletteVersion;
        this.placements = placements;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        // Write header
        buf.writeInt(startX);
        buf.writeInt(startY);
        buf.writeInt(startZ);
        buf.writeByte(side);
        buf.writeInt(dimensionId);
        buf.writeShort(paletteVersion);

        // Write placement count as varint (for small packet optimization)
        writeVarInt(buf, placements.size());

        // Write placements (4 bytes each)
        for (BlockPlacement placement : placements) {
            buf.writeByte(placement.dx);
            buf.writeByte(placement.dy);
            buf.writeByte(placement.dz);
            buf.writeByte(placement.paletteIdx);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        // Read header
        startX = buf.readInt();
        startY = buf.readInt();
        startZ = buf.readInt();
        side = buf.readByte();
        dimensionId = buf.readInt();
        paletteVersion = buf.readShort();

        // Read placement count
        int placementCount = readVarInt(buf);
        placements = new ArrayList<>(placementCount);

        // Read placements
        for (int i = 0; i < placementCount; i++) {
            BlockPlacement placement = new BlockPlacement();
            placement.dx = buf.readByte();
            placement.dy = buf.readByte();
            placement.dz = buf.readByte();
            placement.paletteIdx = buf.readByte();
            placements.add(placement);
        }
    }

    // Varint encoding helpers (reduce packet size for small values)
    private void writeVarInt(ByteBuf buf, int value) {
        while ((value & ~0x7F) != 0) {
            buf.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        buf.writeByte(value);
    }

    private int readVarInt(ByteBuf buf) {
        int value = 0;
        int shift = 0;
        byte b;
        do {
            b = buf.readByte();
            value |= (b & 0x7F) << shift;
            shift += 7;
        } while ((b & 0x80) != 0);
        return value;
    }

    // Getters for validator
    public int getStartX() {
        return startX;
    }

    public int getStartY() {
        return startY;
    }

    public int getStartZ() {
        return startZ;
    }

    public byte getSide() {
        return side;
    }

    public int getDimensionId() {
        return dimensionId;
    }

    public short getPaletteVersion() {
        return paletteVersion;
    }

    public List<BlockPlacement> getPlacements() {
        return placements;
    }

    /**
     * Server-side handler for pattern placement packets. Validates packet through PatternPlacementValidator, then
     * places blocks.
     */
    public static class Handler implements IMessageHandler<PacketPlacePatternBlocks, IMessage> {

        @Override
        public IMessage onMessage(PacketPlacePatternBlocks message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;

            // Get the pattern wand from player's hand
            ItemStack heldItem = player.getHeldItem();
            if (heldItem == null || !(heldItem.getItem() instanceof ItemPatternWand)) {
                return null; // Player not holding pattern wand
            }

            // Validate the placement request
            PatternPlacementValidator validator = new PatternPlacementValidator();
            PatternPlacementValidator.ValidationResult result = validator.validate(player, heldItem, message);

            if (result != PatternPlacementValidator.ValidationResult.OK) {
                // Reject with reason
                player.addChatMessage(new ChatComponentText("§cPattern placement rejected: §f" + result.getMessage()));
                return null;
            }

            // Execute placement
            int placedCount = validator.placeBlocks(player, heldItem, message);

            // Optional: notify client of success
            if (placedCount > 0) {
                player.addChatMessage(new ChatComponentText("§aPlaced §f" + placedCount + " §ablocks"));
            }

            return null;
        }
    }
}
