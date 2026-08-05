package portablejim.bbw.core;

import java.util.Deque;

import net.minecraftforge.common.util.ForgeDirection;

import portablejim.bbw.basics.EnumLock;
import portablejim.bbw.core.pattern.PlaneCandidate;

/**
 * Helper class for plane expansion geometry. Extracted from WandWorker to be shared with PatternWandWorker.
 * 
 * This class handles the logic of enqueueing neighboring blocks during flood-fill expansion, respecting direction and
 * face locks.
 */
public class PlaneExpansion {

    /**
     * Enqueue neighboring candidates based on the placement direction and locks. Propagates (u, v) plane coordinates
     * alongside 3D positions.
     * 
     * @param queue          The queue to add neighbors to
     * @param current        The current candidate being expanded from
     * @param placeDirection The direction blocks are being placed
     * @param directionLock  Which axes are allowed to expand
     * @param faceLock       Which faces are allowed to be built on
     */
    public static void enqueueNeighbors(Deque<PlaneCandidate> queue, PlaneCandidate current,
            ForgeDirection placeDirection, EnumLock directionLock, EnumLock faceLock) {

        int directionMaskInt = directionLock.mask;
        int faceMaskInt = faceLock.mask;

        switch (placeDirection) {
            case DOWN:
            case UP:
                if ((faceMaskInt & EnumLock.UP_DOWN_MASK) > 0) {
                    // For UP/DOWN placement, u=North/South axis, v=East/West axis
                    if ((directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.NORTH),
                                        current.u - 1,
                                        current.v));
                    }
                    if ((directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.EAST),
                                        current.u,
                                        current.v + 1));
                    }
                    if ((directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.SOUTH),
                                        current.u + 1,
                                        current.v));
                    }
                    if ((directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.WEST),
                                        current.u,
                                        current.v - 1));
                    }
                    // Diagonal neighbors
                    if ((directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0
                            && (directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.NORTH).move(ForgeDirection.EAST),
                                        current.u - 1,
                                        current.v + 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.NORTH).move(ForgeDirection.WEST),
                                        current.u - 1,
                                        current.v - 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.SOUTH).move(ForgeDirection.EAST),
                                        current.u + 1,
                                        current.v + 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.SOUTH).move(ForgeDirection.WEST),
                                        current.u + 1,
                                        current.v - 1));
                    }
                }
                break;
            case NORTH:
            case SOUTH:
                if ((faceMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                    // For NORTH/SOUTH placement, u=Up/Down axis, v=East/West axis
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(current.position.move(ForgeDirection.UP), current.u + 1, current.v));
                    }
                    if ((directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.EAST),
                                        current.u,
                                        current.v + 1));
                    }
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN),
                                        current.u - 1,
                                        current.v));
                    }
                    if ((directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.WEST),
                                        current.u,
                                        current.v - 1));
                    }
                    // Diagonal neighbors
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0
                            && (directionMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.UP).move(ForgeDirection.EAST),
                                        current.u + 1,
                                        current.v + 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.UP).move(ForgeDirection.WEST),
                                        current.u + 1,
                                        current.v - 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN).move(ForgeDirection.EAST),
                                        current.u - 1,
                                        current.v + 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN).move(ForgeDirection.WEST),
                                        current.u - 1,
                                        current.v - 1));
                    }
                }
                break;
            case WEST:
            case EAST:
                if ((faceMaskInt & EnumLock.EAST_WEST_MASK) > 0) {
                    // For EAST/WEST placement, u=Up/Down axis, v=North/South axis
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(current.position.move(ForgeDirection.UP), current.u + 1, current.v));
                    }
                    if ((directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.NORTH),
                                        current.u,
                                        current.v - 1));
                    }
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN),
                                        current.u - 1,
                                        current.v));
                    }
                    if ((directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.SOUTH),
                                        current.u,
                                        current.v + 1));
                    }
                    // Diagonal neighbors
                    if ((directionMaskInt & EnumLock.UP_DOWN_MASK) > 0
                            && (directionMaskInt & EnumLock.NORTH_SOUTH_MASK) > 0) {
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.UP).move(ForgeDirection.NORTH),
                                        current.u + 1,
                                        current.v - 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.UP).move(ForgeDirection.SOUTH),
                                        current.u + 1,
                                        current.v + 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN).move(ForgeDirection.NORTH),
                                        current.u - 1,
                                        current.v - 1));
                        queue.add(
                                new PlaneCandidate(
                                        current.position.move(ForgeDirection.DOWN).move(ForgeDirection.SOUTH),
                                        current.u - 1,
                                        current.v + 1));
                    }
                }
                break;
            case UNKNOWN:
                // No expansion for unknown direction
                break;
        }
    }
}
