package dev.monclient.client.scan;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns per-chunk statistics into clustered, scored results. Pure Java. */
public final class BaseDetector {
    /** A chunk needs at least this score to take part in a cluster. */
    public static final double CHUNK_MIN = 5.0;

    private BaseDetector() {}

    public static long key(int cx, int cz) {
        return (cx & 0xFFFFFFFFL) | ((long) cz << 32);
    }

    public static int keyX(long key) {
        return (int) key;
    }

    public static int keyZ(long key) {
        return (int) (key >> 32);
    }

    // ------------------------------------------------------------------ bases

    /**
     * @param scale    how much score is needed for ~63% confidence (smaller = more sensitive)
     * @param minConf  results below this confidence (0..100) are dropped
     */
    public static List<BaseResult> findBases(Map<Long, ChunkStats> chunks, double scale, int minConf) {
        Map<Long, Double> scores = new HashMap<>();
        for (Map.Entry<Long, ChunkStats> e : chunks.entrySet()) {
            double s = e.getValue().rawScore();
            if (s >= CHUNK_MIN) scores.put(e.getKey(), s);
        }

        List<BaseResult> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long start : scores.keySet()) {
            if (!seen.add(start)) continue;

            int[] counts = new int[BlockClass.COUNT];
            int[] box = ChunkStats.emptyBox();
            double raw = 0;
            double tunnelPts = 0;
            int tunnelRuns = 0;
            double natural = 0;
            int n = 0;

            ArrayDeque<Long> stack = new ArrayDeque<>();
            stack.push(start);
            while (!stack.isEmpty()) {
                long k = stack.pop();
                ChunkStats cs = chunks.get(k);
                n++;
                raw += scores.get(k);
                tunnelPts += cs.tunnelScore();
                tunnelRuns += cs.tunnelRuns;
                natural = Math.max(natural, cs.naturalEvidence());
                for (int i = 0; i < counts.length; i++) counts[i] += cs.counts[i];
                if (ChunkStats.hasBox(cs.box)) {
                    ChunkStats.merge(box, cs.box);
                } else {
                    ChunkStats.grow(box, cs.cx * 16, 0, cs.cz * 16);
                    ChunkStats.grow(box, cs.cx * 16 + 15, 0, cs.cz * 16 + 15);
                }
                int cx = keyX(k);
                int cz = keyZ(k);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) continue;
                        long nk = key(cx + dx, cz + dz);
                        if (scores.containsKey(nk) && seen.add(nk)) stack.push(nk);
                    }
                }
            }

            int conf = confidence(raw, diversity(counts, tunnelRuns), natural, scale);
            if (conf < minConf) continue;

            boolean tunnelsOnly = raw > 0 && tunnelPts / raw > 0.6;
            out.add(new BaseResult(box[0], box[1], box[2], box[3], box[4], box[5], conf, n,
                    tunnelsOnly ? "POTENTIAL TUNNELS" : "POTENTIAL BASE",
                    describe(counts, tunnelRuns, natural)));
        }
        out.sort(Comparator.comparingInt(BaseResult::confidence).reversed());
        return out;
    }

    /** Number of distinct "kinds of evidence" present (0..11). */
    public static int diversity(int[] c, int tunnelRuns) {
        int d = 0;
        if (c[BlockClass.CONTAINER] >= 1) d++;
        if (c[BlockClass.CRAFTING] >= 1) d++;
        if (c[BlockClass.BED] >= 1) d++;
        if (c[BlockClass.DOOR] >= 1) d++;
        if (c[BlockClass.REDSTONE] >= 1) d++;
        if (c[BlockClass.VALUABLE] >= 1) d++;
        if (c[BlockClass.BUILDING] >= 30) d++;
        if (c[BlockClass.GLASS] >= 6) d++;
        if (c[BlockClass.LIGHT] >= 3) d++;
        if (c[BlockClass.DECOR] >= 4) d++;
        if (tunnelRuns >= 3) d++;
        return d;
    }

    public static int confidence(double raw, int diversity, double natural, double scale) {
        double base = 1.0 - Math.exp(-raw / scale);
        double div = 0.5 + 0.5 * Math.min(1.0, diversity / 4.0);
        double nat = 1.0 - 0.9 * natural;
        int v = (int) Math.round(100.0 * base * div * nat);
        return Math.max(0, Math.min(99, v));
    }

    private static String describe(int[] c, int tunnelRuns, double natural) {
        // top contributors by weighted points
        List<int[]> parts = new ArrayList<>(); // {type, count, points*100}
        for (int t = BlockClass.FIRST_SCORED; t <= BlockClass.LAST_SCORED; t++) {
            if (c[t] <= 0) continue;
            int pts = (int) Math.round(100 * BlockClass.weight(t) * Math.min(c[t], BlockClass.cap(t) * 4));
            parts.add(new int[]{t, c[t], pts});
        }
        parts.sort((a, b) -> Integer.compare(b[2], a[2]));
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        if (tunnelRuns > 0) {
            sb.append(tunnelRuns).append(" tunnel runs");
            shown++;
        }
        for (int[] p : parts) {
            if (shown >= 4) break;
            if (sb.length() > 0) sb.append(", ");
            sb.append(p[1]).append(' ').append(BlockClass.name(p[0]));
            shown++;
        }
        if (natural >= 0.5) sb.append("  (near a natural structure)");
        return sb.toString();
    }

    // ------------------------------------------------------------------ natural structures

    public static List<StructureResult> findStructures(Map<Long, ChunkStats> chunks) {
        Map<Long, StructureKind> kinds = new HashMap<>();
        for (Map.Entry<Long, ChunkStats> e : chunks.entrySet()) {
            StructureKind k = e.getValue().bestStructure();
            if (k != null) kinds.put(e.getKey(), k);
        }
        List<StructureResult> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Map.Entry<Long, StructureKind> start : kinds.entrySet()) {
            if (!seen.add(start.getKey())) continue;
            StructureKind kind = start.getValue();
            int[] box = ChunkStats.emptyBox();
            double ev = 0;
            int n = 0;
            ArrayDeque<Long> stack = new ArrayDeque<>();
            stack.push(start.getKey());
            while (!stack.isEmpty()) {
                long k = stack.pop();
                ChunkStats cs = chunks.get(k);
                n++;
                ev = Math.max(ev, cs.evidence(kind));
                if (ChunkStats.hasBox(cs.sigBox)) {
                    ChunkStats.merge(box, cs.sigBox);
                } else {
                    ChunkStats.grow(box, cs.cx * 16, 0, cs.cz * 16);
                    ChunkStats.grow(box, cs.cx * 16 + 15, 0, cs.cz * 16 + 15);
                }
                int cx = keyX(k);
                int cz = keyZ(k);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) continue;
                        long nk = key(cx + dx, cz + dz);
                        if (kinds.get(nk) == kind && seen.add(nk)) stack.push(nk);
                    }
                }
            }
            out.add(new StructureResult(kind, box[0], box[1], box[2], box[3], box[4], box[5],
                    (int) Math.round(ev * 100), n));
        }
        out.sort(Comparator.comparingInt(StructureResult::confidence).reversed());
        return out;
    }
}
