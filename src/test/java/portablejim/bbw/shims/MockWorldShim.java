package portablejim.bbw.shims;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import portablejim.bbw.basics.Point3d;

/**
 * Mock world implementation for testing without Minecraft runtime.
 */
public class MockWorldShim implements IWorldShim {

    private final Map<Point3d, Block> blocks = new HashMap<>();
    private final Map<Point3d, Integer> metadata = new HashMap<>();
    private final Map<Point3d, TileEntity> tiles = new HashMap<>();
    private boolean checkEntities = false;

    public void setBlock(Point3d point, Block block, int meta) {
        blocks.put(point, block);
        metadata.put(point, meta);
    }

    public void setTile(Point3d point, TileEntity tile) {
        tiles.put(point, tile);
    }

    public void setCheckEntities(boolean value) {
        this.checkEntities = value;
    }

    @Override
    public Block getBlock(Point3d point) {
        return blocks.getOrDefault(point, Blocks.air);
    }

    @Override
    public TileEntity getTile(Point3d point) {
        return tiles.get(point);
    }

    @Override
    public boolean blockIsAir(Point3d point) {
        Block block = getBlock(point);
        return block == null || block == Blocks.air;
    }

    @Override
    public World getWorld() {
        // For tests that don't need actual world access
        return null;
    }

    @Override
    public boolean copyBlock(Point3d originalBlock, Point3d blockPos) {
        Block block = getBlock(originalBlock);
        int meta = getMetadata(originalBlock);
        setBlock(blockPos, block, meta);
        return true;
    }

    @Override
    public void setBlockToAir(Point3d blockPos) {
        blocks.put(blockPos, Blocks.air);
        metadata.put(blockPos, 0);
    }

    @Override
    public int getMetadata(Point3d blockPos) {
        return metadata.getOrDefault(blockPos, 0);
    }

    @Override
    public boolean entitiesInBox(AxisAlignedBB box) {
        return checkEntities;
    }

    @Override
    public void playPlaceAtBlock(Point3d position, Block blockType) {
        // No-op for testing
    }

    @Override
    public boolean setBlock(Point3d originalPosition, Point3d position, Block placeBlock, int placeMeta,
            boolean shouldCopyNBT) {
        setBlock(position, placeBlock, placeMeta);
        if (shouldCopyNBT) {
            TileEntity tile = getTile(originalPosition);
            if (tile != null) {
                setTile(position, tile);
            }
        }
        return true;
    }
}
