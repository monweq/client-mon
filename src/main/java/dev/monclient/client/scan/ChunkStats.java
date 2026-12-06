package dev.monclient.client.scan;

/** Per-chunk accumulator: block counts per category, tunnel runs and bounding boxes. */
public final class ChunkStats {
    public final int cx;
    public final int cz;
    public final int[] counts = new int[BlockClass.COUNT];
    public int tunnelRuns;
    /** Box (minX,minY,minZ,maxX,maxY,maxZ) of blocks that make up a "player built" structure. */
    public final int[] box = emptyBox();
    /** Box of structure-signature blocks. */
    public final int[] sigBox = emptyBox();

    public ChunkStats(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
    }

    public static int[] emptyBox() {
        return new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
    }

    public static boolean hasBox(int[] b) {
        return b[0] <= b[3];
    }

    public static void grow(int[] b, int x, int y, int z) {
        if (x < b[0]) b[0] = x;
        if (y < b[1]) b[1] = y;
        if (z < b[2]) b[2] = z;
        if (x > b[3]) b[3] = x;
        if (y > b[4]) b[4] = y;
        if (z > b[5]) b[5] = z;
    }

    public static void merge(int[] into, int[] from) {
        if (!hasBox(from)) return;
        grow(into, from[0], from[1], from[2]);
        grow(into, from[3], from[4], from[5]);
    }

    /** Weighted "player built" score of this chunk (each category capped so one chunk cannot dominate). */
    public double rawScore() {
        double s = 0;
        for (int t = BlockClass.FIRST_SCORED; t <= BlockClass.LAST_SCORED; t++) {
            s += BlockClass.weight(t) * Math.min(counts[t], BlockClass.cap(t));
        }
        s += BlockClass.TUNNEL_WEIGHT * Math.min(tunnelRuns, BlockClass.TUNNEL_CAP);
        return s;
    }

    /** Points contributed by tunnel runs only. */
    public double tunnelScore() {
        return BlockClass.TUNNEL_WEIGHT * Math.min(tunnelRuns, BlockClass.TUNNEL_CAP);
    }

    /** 0..1 evidence that this chunk belongs to the given generated structure. */
    public double evidence(StructureKind k) {
        int[] c = counts;
        switch (k) {
            case VILLAGE:
                if (c[BlockClass.BELL] >= 1) return 0.9;
                if (c[BlockClass.HAY] >= 2 && c[BlockClass.PATH] >= 4) return 0.85;
                if (c[BlockClass.PATH] >= 10 && c[BlockClass.DOOR] >= 3) return 0.75;
                return 0;
            case MINESHAFT:
                if (c[BlockClass.COBWEB] >= 2 && c[BlockClass.RAIL] >= 4) return 0.9;
                return c[BlockClass.COBWEB] >= 6 ? 0.5 : 0;
            case STRONGHOLD: return c[BlockClass.STRONGHOLD] >= 1 ? 0.9 : 0;
            case ANCIENT_CITY: return c[BlockClass.SCULK] >= 3 ? 0.9 : 0;
            case TRIAL_CHAMBER: return c[BlockClass.TRIAL] >= 1 ? 0.9 : 0;
            case END_CITY: return c[BlockClass.PURPUR] >= 6 ? 0.9 : 0;
            case OCEAN_MONUMENT: return c[BlockClass.PRISMARINE] >= 12 ? 0.9 : 0;
            case NETHER_FORTRESS: return c[BlockClass.FORTRESS] >= 6 ? 0.8 : 0;
            case BASTION: return c[BlockClass.BASTION] >= 1 ? 0.8 : 0;
            case DUNGEON: return c[BlockClass.SPAWNER] >= 1 ? 0.35 : 0;
            default: return 0;
        }
    }

    /** Highest-evidence structure kind or {@code null}. */
    public StructureKind bestStructure() {
        StructureKind best = null;
        double bestE = 0;
        for (StructureKind k : StructureKind.values()) {
            double e = evidence(k);
            if (e > bestE) {
                bestE = e;
                best = k;
            }
        }
        return best;
    }

    public double naturalEvidence() {
        double m = 0;
        for (StructureKind k : StructureKind.values()) m = Math.max(m, evidence(k));
        return m;
    }

    /** Worth keeping in the result cache. */
    public boolean relevant() {
        return rawScore() >= 1.0 || naturalEvidence() > 0;
    }
}
