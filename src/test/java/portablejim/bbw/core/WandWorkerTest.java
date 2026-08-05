package portablejim.bbw.core;

import static org.junit.Assert.*;

import java.util.LinkedList;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Before;
import org.junit.Test;

import portablejim.bbw.basics.EnumFluidLock;
import portablejim.bbw.basics.EnumLock;
import portablejim.bbw.basics.Point3d;
import portablejim.bbw.core.wands.IWand;
import portablejim.bbw.core.wands.MockWand;
import portablejim.bbw.shims.MockPlayerShim;
import portablejim.bbw.shims.MockWorldShim;

/**
 * Characterization tests for WandWorker. These tests document the current behavior before refactoring.
 */
public class WandWorkerTest {

    private MockWorldShim world;
    private MockPlayerShim player;
    private IWand wand;

    @Before
    public void setUp() {
        world = new MockWorldShim();
        player = new MockPlayerShim();
        wand = new MockWand(100);
    }

    /**
     * Test basic horizontal expansion (UP direction, NOLOCK). Click on a stone block, place upward, should expand in
     * all horizontal directions.
     */
    @Test
    public void testBasicHorizontalExpansion_UP_NOLOCK() {
        // Arrange: Create a 3x3 floor of stone at y=64
        Block stone = Blocks.stone;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                world.setBlock(new Point3d(x, 64, z), stone, 0);
            }
        }

        Point3d clickedBlock = new Point3d(0, 64, 0);
        WandWorker worker = new WandWorker(wand, player, world);

        // Act: Get positions for placing upward with no lock
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.UP,
                100,
                EnumLock.NOLOCK,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should find all 9 positions (3x3 grid at y=65)
        assertEquals("Should find all 9 positions in 3x3 grid", 9, positions.size());

        // Verify all positions are at y=65 (one above the clicked block)
        for (Point3d pos : positions) {
            assertEquals("All positions should be at y=65", 65, pos.y);
            assertTrue("X should be in range [-1, 1]", pos.x >= -1 && pos.x <= 1);
            assertTrue("Z should be in range [-1, 1]", pos.z >= -1 && pos.z <= 1);
        }

        // Verify center position is first
        assertEquals(
                "First position should be directly above clicked block",
                new Point3d(0, 65, 0),
                positions.getFirst());
    }

    /**
     * Test horizontal lock (UP direction, NORTHSOUTH lock). Should only expand North/South, not East/West.
     */
    @Test
    public void testHorizontalLock_UP_NORTHSOUTH() {
        // Arrange: Create a long line of stone running North-South
        Block stone = Blocks.stone;
        for (int z = -3; z <= 3; z++) {
            for (int x = -1; x <= 1; x++) {
                world.setBlock(new Point3d(x, 64, z), stone, 0);
            }
        }

        Point3d clickedBlock = new Point3d(0, 64, 0);
        WandWorker worker = new WandWorker(wand, player, world);

        // Act: Get positions with NORTHSOUTH lock
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.UP,
                100,
                EnumLock.NORTHSOUTH,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should only expand in North-South direction (x=0)
        for (Point3d pos : positions) {
            assertEquals("All positions should have x=0 (no East-West expansion)", 0, pos.x);
            assertEquals("All positions should be at y=65", 65, pos.y);
        }

        // Should find 7 positions (z from -3 to 3, only at x=0)
        assertEquals("Should find 7 positions in North-South line", 7, positions.size());
    }

    /**
     * Test EASTWEST lock (UP direction).
     */
    @Test
    public void testHorizontalLock_UP_EASTWEST() {
        // Arrange: Create a line running East-West
        Block stone = Blocks.stone;
        for (int x = -3; x <= 3; x++) {
            for (int z = -1; z <= 1; z++) {
                world.setBlock(new Point3d(x, 64, z), stone, 0);
            }
        }

        Point3d clickedBlock = new Point3d(0, 64, 0);
        WandWorker worker = new WandWorker(wand, player, world);

        // Act
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.UP,
                100,
                EnumLock.EASTWEST,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should only expand East-West (z=0)
        for (Point3d pos : positions) {
            assertEquals("All positions should have z=0 (no North-South expansion)", 0, pos.z);
            assertEquals("All positions should be at y=65", 65, pos.y);
        }

        assertEquals("Should find 7 positions in East-West line", 7, positions.size());
    }

    /**
     * Test maxBlocks limit.
     */
    @Test
    public void testMaxBlocksLimit() {
        // Arrange: Create a large floor
        Block stone = Blocks.stone;
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                world.setBlock(new Point3d(x, 64, z), stone, 0);
            }
        }

        Point3d clickedBlock = new Point3d(0, 64, 0);
        IWand limitedWand = new MockWand(10); // Limit to 10 blocks
        WandWorker worker = new WandWorker(limitedWand, player, world);

        // Act
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.UP,
                10,
                EnumLock.NOLOCK,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should respect the limit
        assertEquals("Should respect maxBlocks limit", 10, positions.size());
    }

    /**
     * Test that different metadata blocks are not matched.
     */
    @Test
    public void testMetadataMismatch() {
        // Arrange: Create a floor with mixed metadata
        Block stone = Blocks.stone;
        world.setBlock(new Point3d(0, 64, 0), stone, 0);
        world.setBlock(new Point3d(1, 64, 0), stone, 1); // Different metadata
        world.setBlock(new Point3d(-1, 64, 0), stone, 0);
        world.setBlock(new Point3d(0, 64, 1), stone, 0);
        world.setBlock(new Point3d(0, 64, -1), stone, 0);

        Point3d clickedBlock = new Point3d(0, 64, 0);
        WandWorker worker = new WandWorker(wand, player, world);

        // Act
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.UP,
                100,
                EnumLock.NOLOCK,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should only find blocks with matching metadata (0)
        assertEquals("Should only match metadata 0", 4, positions.size());

        // Verify none of the positions have the mismatched metadata block
        for (Point3d pos : positions) {
            Point3d supportingBlock = pos.move(ForgeDirection.DOWN);
            int meta = world.getMetadata(supportingBlock);
            assertEquals("All supporting blocks should have metadata 0", 0, meta);
        }
    }

    /**
     * Test vertical placement (NORTH direction).
     */
    @Test
    public void testVerticalPlacement_NORTH() {
        // Arrange: Create a vertical wall facing North
        Block stone = Blocks.stone;
        for (int y = 64; y <= 67; y++) {
            for (int x = -1; x <= 1; x++) {
                world.setBlock(new Point3d(x, y, 5), stone, 0);
            }
        }

        Point3d clickedBlock = new Point3d(0, 64, 5);
        WandWorker worker = new WandWorker(wand, player, world);

        // Act: Place blocks to the North
        LinkedList<Point3d> positions = worker.getBlockPositionList(
                clickedBlock,
                ForgeDirection.NORTH,
                100,
                EnumLock.NOLOCK,
                EnumLock.NOLOCK,
                EnumFluidLock.STOPAT,
                false);

        // Assert: Should find all positions in the vertical plane
        assertTrue("Should find multiple positions", positions.size() > 0);

        // All positions should be at z=4 (one block North of the wall)
        for (Point3d pos : positions) {
            assertEquals("All positions should be at z=4 (North of wall)", 4, pos.z);
        }
    }
}
