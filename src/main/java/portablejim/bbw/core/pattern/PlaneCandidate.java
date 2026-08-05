package portablejim.bbw.core.pattern;

import portablejim.bbw.basics.Point3d;

/**
 * Represents a candidate block position along with its (u, v) coordinates within the placement plane. Used by both
 * WandWorker and PatternWandWorker.
 */
public class PlaneCandidate {

    public final Point3d position;
    public final int u;
    public final int v;

    public PlaneCandidate(Point3d position, int u, int v) {
        this.position = position;
        this.u = u;
        this.v = v;
    }

    /**
     * Create a candidate at the origin with (0, 0) plane coordinates.
     */
    public PlaneCandidate(Point3d position) {
        this(position, 0, 0);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        PlaneCandidate that = (PlaneCandidate) o;
        return u == that.u && v == that.v && position.equals(that.position);
    }

    @Override
    public int hashCode() {
        int result = position.hashCode();
        result = 31 * result + u;
        result = 31 * result + v;
        return result;
    }

    @Override
    public String toString() {
        return String.format("PlaneCandidate{pos=%s, u=%d, v=%d}", position, u, v);
    }
}
