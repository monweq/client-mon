package dev.monclient.client.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BaseDetectionTest {
    private static final int B = BlockClass.classify("oak_planks");

    private static int idx(int x, int y, int z) {
        return (y << 8) | (z << 4) | x;
    }

    /** Section full of natural stone with some random ore / other blocks, no player blocks. */
    private static byte[] terrain(long seed) {
        Random r = new Random(seed);
        byte[] t = new byte[4096];
        for (int i = 0; i < t.length; i++) {
            int v = r.nextInt(100);
            t[i] = (byte) (v < 85 ? BlockClass.STONE : v < 95 ? BlockClass.OTHER : BlockClass.AIR);
        }
        return t;
    }

    /** A small house: planks shell, door, beds, chests, furnaces, crafting table, torches, glass. */
    private static byte[] house() {
        byte[] t = new byte[4096];
        for (int x = 2; x <= 12; x++) {
            for (int z = 2; z <= 12; z++) {
                t[idx(x, 0, z)] = (byte) B;
                for (int y = 1; y <= 3; y++) {
                    boolean wall = x == 2 || x == 12 || z == 2 || z == 12;
                    if (wall) t[idx(x, y, z)] = (byte) B;
                }
                t[idx(x, 4, z)] = (byte) B;
            }
        }
        t[idx(7, 1, 2)] = (byte) BlockClass.classify("oak_door");
        t[idx(7, 2, 2)] = (byte) BlockClass.classify("oak_door");
        for (int i = 0; i < 4; i++) t[idx(4 + i, 1, 11)] = (byte) BlockClass.classify("chest");
        t[idx(10, 1, 4)] = (byte) BlockClass.classify("furnace");
        t[idx(10, 1, 5)] = (byte) BlockClass.classify("furnace");
        t[idx(10, 1, 6)] = (byte) BlockClass.classify("crafting_table");
        t[idx(4, 1, 4)] = (byte) BlockClass.classify("red_bed");
        t[idx(5, 1, 4)] = (byte) BlockClass.classify("red_bed");
        for (int i = 0; i < 4; i++) t[idx(3, 2, 4 + i * 2)] = (byte) BlockClass.classify("wall_torch");
        for (int i = 0; i < 4; i++) t[idx(12, 2, 4 + i)] = (byte) BlockClass.classify("glass_pane");
        return t;
    }

    private static ChunkStats scan(int cx, int cz, byte[] section, int baseY, boolean tunnels) {
        ChunkStats st = new ChunkStats(cx, cz);
        SectionAnalyzer.analyze(section, cx * 16, baseY, cz * 16, st, tunnels);
        return st;
    }

    @Test
    void classifiesCommonBlocks() {
        assertEquals(BlockClass.BUILDING, BlockClass.classify("oak_planks"));
        assertEquals(BlockClass.CONTAINER, BlockClass.classify("chest"));
        assertEquals(BlockClass.CONTAINER, BlockClass.classify("cyan_shulker_box"));
        assertEquals(BlockClass.STONE, BlockClass.classify("stone"));
        assertEquals(BlockClass.STONE, BlockClass.classify("diamond_ore"));
        assertEquals(BlockClass.BED, BlockClass.classify("red_bed"));
        assertEquals(BlockClass.DOOR, BlockClass.classify("iron_trapdoor"));
        assertEquals(BlockClass.GLASS, BlockClass.classify("light_blue_stained_glass_pane"));
        assertEquals(BlockClass.DECOR, BlockClass.classify("oak_wall_sign"));
        assertEquals(BlockClass.DECOR, BlockClass.classify("white_carpet"));
        assertEquals(BlockClass.OTHER, BlockClass.classify("moss_carpet"));
        assertEquals(BlockClass.OTHER, BlockClass.classify("oak_log"));
        assertEquals(BlockClass.BUILDING, BlockClass.classify("stripped_oak_log"));
        assertEquals(BlockClass.OTHER, BlockClass.classify("deepslate_bricks"));
        assertEquals(BlockClass.OTHER, BlockClass.classify("polished_basalt"));
        assertEquals(BlockClass.BELL, BlockClass.classify("bell"));
        assertEquals(BlockClass.AIR, BlockClass.classify("cave_air"));
    }

    @Test
    void naturalTerrainIsNeverReported() {
        Map<Long, ChunkStats> map = new HashMap<>();
        for (int cx = 0; cx < 6; cx++) {
            for (int cz = 0; cz < 6; cz++) {
                ChunkStats st = new ChunkStats(cx, cz);
                for (int s = 0; s < 8; s++) {
                    SectionAnalyzer.analyze(terrain(cx * 31L + cz * 17L + s), cx * 16, -64 + s * 16, cz * 16, st, true);
                }
                if (st.relevant()) map.put(BaseDetector.key(cx, cz), st);
            }
        }
        assertTrue(BaseDetector.findBases(map, 40, 30).isEmpty());
        assertTrue(BaseDetector.findStructures(map).isEmpty());
    }

    @Test
    void singleHouseIsDetectedWithCorrectBounds() {
        ChunkStats st = scan(5, -3, house(), 64, false);
        Map<Long, ChunkStats> map = new HashMap<>();
        map.put(BaseDetector.key(5, -3), st);

        List<BaseResult> res = BaseDetector.findBases(map, 40, 30);
        assertEquals(1, res.size());
        BaseResult r = res.get(0);
        assertTrue(r.confidence() >= 60, "confidence was " + r.confidence());
        assertEquals("POTENTIAL BASE", r.title());
        // x: chunk 5 -> 80.., house spans local x 2..12
        assertTrue(r.minX() >= 80 + 2 && r.maxX() <= 80 + 12, "x " + r.minX() + ".." + r.maxX());
        assertTrue(r.minZ() >= -48 + 2 && r.maxZ() <= -48 + 12, "z " + r.minZ() + ".." + r.maxZ());
        assertTrue(r.minY() >= 64 && r.maxY() <= 64 + 4);
        assertTrue(r.detail().contains("storage"));
    }

    @Test
    void adjacentChunksMergeIntoOneBase() {
        Map<Long, ChunkStats> map = new HashMap<>();
        map.put(BaseDetector.key(0, 0), scan(0, 0, house(), 64, false));
        map.put(BaseDetector.key(1, 0), scan(1, 0, house(), 64, false));
        map.put(BaseDetector.key(1, 1), scan(1, 1, house(), 64, false));
        map.put(BaseDetector.key(10, 10), scan(10, 10, house(), 64, false));
        List<BaseResult> res = BaseDetector.findBases(map, 40, 30);
        assertEquals(2, res.size());
        BaseResult big = res.get(0).chunkCount() >= res.get(1).chunkCount() ? res.get(0) : res.get(1);
        assertEquals(3, big.chunkCount());
        assertTrue(big.minX() < 16 && big.maxX() >= 16);
        assertTrue(big.maxZ() >= 16);
    }

    @Test
    void lonelyChestIsIgnored() {
        byte[] t = new byte[4096];
        t[idx(3, 3, 3)] = (byte) BlockClass.classify("chest");
        Map<Long, ChunkStats> map = new HashMap<>();
        map.put(BaseDetector.key(0, 0), scan(0, 0, t, 64, false));
        assertTrue(BaseDetector.findBases(map, 40, 30).isEmpty());
    }

    @Test
    void villageIsMuchLessConfidentThanARealBase() {
        // same building blocks, plus village signature (bell, hay, paths)
        byte[] v = house();
        v[idx(8, 1, 8)] = (byte) BlockClass.classify("bell");
        for (int i = 0; i < 6; i++) v[idx(1, 0, 1 + i)] = (byte) BlockClass.classify("dirt_path");
        v[idx(13, 1, 3)] = (byte) BlockClass.classify("hay_block");
        v[idx(13, 1, 4)] = (byte) BlockClass.classify("hay_block");

        Map<Long, ChunkStats> village = new HashMap<>();
        village.put(BaseDetector.key(0, 0), scan(0, 0, v, 64, false));
        Map<Long, ChunkStats> base = new HashMap<>();
        base.put(BaseDetector.key(0, 0), scan(0, 0, house(), 64, false));

        assertTrue(BaseDetector.findBases(village, 40, 30).isEmpty(), "village should be filtered out");
        assertEquals(1, BaseDetector.findBases(base, 40, 30).size());

        List<StructureResult> s = BaseDetector.findStructures(village);
        assertEquals(1, s.size());
        assertEquals(StructureKind.VILLAGE, s.get(0).kind());
    }

    @Test
    void tunnelsAreDetectedAndStripMinesAreReported() {
        // stone with 1x2 corridors running along X at z = 2,5,8,11,14
        byte[] t = new byte[4096];
        java.util.Arrays.fill(t, (byte) BlockClass.STONE);
        for (int z = 2; z <= 14; z += 3) {
            for (int x = 0; x < 16; x++) {
                t[idx(x, 5, z)] = (byte) BlockClass.AIR;
                t[idx(x, 6, z)] = (byte) BlockClass.AIR;
            }
        }
        ChunkStats st = scan(0, 0, t, 0, true);
        assertEquals(5, st.tunnelRuns);
        assertEquals(0, scan(0, 0, t, 0, false).tunnelRuns);

        // a big network (5x5 chunks) is reported, labelled as tunnels
        Map<Long, ChunkStats> map = new HashMap<>();
        for (int cx = 0; cx < 5; cx++) {
            for (int cz = 0; cz < 5; cz++) map.put(BaseDetector.key(cx, cz), scan(cx, cz, t, 0, true));
        }
        List<BaseResult> res = BaseDetector.findBases(map, 40, 30);
        assertEquals(1, res.size());
        assertEquals("POTENTIAL TUNNELS", res.get(0).title());
        // one lone tunnel chunk is not reported
        Map<Long, ChunkStats> one = new HashMap<>();
        one.put(BaseDetector.key(0, 0), scan(0, 0, t, 0, true));
        assertTrue(BaseDetector.findBases(one, 40, 30).isEmpty());
    }

    @Test
    void naturalCavesWithoutStraightCorridorsAreNotTunnels() {
        byte[] t = new byte[4096];
        java.util.Arrays.fill(t, (byte) BlockClass.STONE);
        // a wide open cavern (no side walls) and a short 5-block tunnel
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            t[idx(x, 8, z)] = (byte) BlockClass.AIR;
            t[idx(x, 9, z)] = (byte) BlockClass.AIR;
        }
        for (int x = 0; x < 5; x++) {
            t[idx(x, 2, 7)] = (byte) BlockClass.AIR;
            t[idx(x, 3, 7)] = (byte) BlockClass.AIR;
        }
        assertEquals(0, scan(0, 0, t, 0, true).tunnelRuns);
    }

    @Test
    void sensitivityChangesConfidence() {
        int low = BaseDetector.confidence(18, 5, 0, 60);
        int mid = BaseDetector.confidence(18, 5, 0, 40);
        int high = BaseDetector.confidence(18, 5, 0, 22);
        assertTrue(low < mid && mid < high);
    }

    @Test
    void keysRoundTrip() {
        for (int cx : new int[]{-30000, -1, 0, 1, 29999}) {
            for (int cz : new int[]{-30000, -1, 0, 1, 29999}) {
                long k = BaseDetector.key(cx, cz);
                assertEquals(cx, BaseDetector.keyX(k));
                assertEquals(cz, BaseDetector.keyZ(k));
            }
        }
        assertFalse(BaseDetector.key(1, 2) == BaseDetector.key(2, 1));
    }
}
