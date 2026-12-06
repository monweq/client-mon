package dev.monclient.client.scan;

/**
 * Analyses one 16x16x16 section given as a block-category array in vanilla order
 * {@code index = (y << 8) | (z << 4) | x}. Pure Java so it can be unit tested.
 */
public final class SectionAnalyzer {
    /** Tunnel detection is only done in sections that end at or below this world height. */
    public static final int TUNNEL_MAX_Y = 64;
    public static final int MIN_RUN = 8;

    private SectionAnalyzer() {}

    public static void analyze(byte[] types, int baseX, int baseY, int baseZ, ChunkStats st, boolean tunnels) {
        int air = 0;
        int stone = 0;
        for (int i = 0; i < 4096; i++) {
            int t = types[i];
            if (t == BlockClass.AIR) {
                air++;
                continue;
            }
            if (t == BlockClass.STONE) {
                stone++;
                continue;
            }
            if (t == BlockClass.OTHER) continue;
            st.counts[t]++;
            int x = baseX + (i & 15);
            int z = baseZ + ((i >> 4) & 15);
            int y = baseY + (i >> 8);
            if (BlockClass.growsBase(t)) ChunkStats.grow(st.box, x, y, z);
            else if (BlockClass.isSignature(t)) ChunkStats.grow(st.sigBox, x, y, z);
        }
        if (tunnels && baseY + 16 <= TUNNEL_MAX_Y && air >= 16 && stone >= 300) {
            tunnelRuns(types, baseX, baseY, baseZ, st);
        }
    }

    private static int at(byte[] t, int x, int y, int z) {
        return t[(y << 8) | (z << 4) | x];
    }

    /**
     * Counts straight corridors: air cells with 2 blocks of headroom, a natural solid floor, ceiling and
     * both side walls, in unbroken runs of at least {@link #MIN_RUN} cells along X or Z.
     */
    private static void tunnelRuns(byte[] t, int bx, int by, int bz, ChunkStats st) {
        final int S = BlockClass.STONE;
        final int A = BlockClass.AIR;
        for (int y = 1; y <= 13; y++) {
            // runs along X (walls at z-1 / z+1)
            for (int z = 1; z <= 14; z++) {
                int run = 0;
                for (int x = 0; x <= 16; x++) {
                    boolean ok = x < 16
                            && at(t, x, y, z) == A && at(t, x, y + 1, z) == A
                            && at(t, x, y - 1, z) == S && at(t, x, y + 2, z) == S
                            && at(t, x, y, z - 1) == S && at(t, x, y, z + 1) == S
                            && at(t, x, y + 1, z - 1) == S && at(t, x, y + 1, z + 1) == S;
                    if (ok) {
                        run++;
                    } else {
                        if (run >= MIN_RUN) {
                            st.tunnelRuns++;
                            ChunkStats.grow(st.box, bx + x - run, by + y, bz + z);
                            ChunkStats.grow(st.box, bx + x - 1, by + y + 1, bz + z);
                        }
                        run = 0;
                    }
                }
            }
            // runs along Z (walls at x-1 / x+1)
            for (int x = 1; x <= 14; x++) {
                int run = 0;
                for (int z = 0; z <= 16; z++) {
                    boolean ok = z < 16
                            && at(t, x, y, z) == A && at(t, x, y + 1, z) == A
                            && at(t, x, y - 1, z) == S && at(t, x, y + 2, z) == S
                            && at(t, x - 1, y, z) == S && at(t, x + 1, y, z) == S
                            && at(t, x - 1, y + 1, z) == S && at(t, x + 1, y + 1, z) == S;
                    if (ok) {
                        run++;
                    } else {
                        if (run >= MIN_RUN) {
                            st.tunnelRuns++;
                            ChunkStats.grow(st.box, bx + x, by + y, bz + z - run);
                            ChunkStats.grow(st.box, bx + x, by + y + 1, bz + z - 1);
                        }
                        run = 0;
                    }
                }
            }
        }
    }
}
