package dev.monclient.client.scan;

import dev.monclient.client.core.MonClient;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.Registries;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads the chunks the server has already sent to this client and turns them into results.
 *
 * <p>It only ever reads block data that is loaded on the client; it never requests extra data from the server.
 * Work is sliced into a small time budget per tick (chunk data is not thread safe to read from another
 * thread), so Minecraft never freezes. Results are cached per chunk.
 */
public final class ScanService {
    public static final ScanService INSTANCE = new ScanService();

    private static final int MAX_CACHED_CHUNKS = 6000;

    private final Map<Long, ChunkStats> results = new HashMap<>();
    private final Set<Long> scanned = new HashSet<>();
    private final ArrayDeque<Long> queue = new ArrayDeque<>();
    private final Map<Block, Byte> blockCache = new HashMap<>();
    private final byte[] sectionTypes = new byte[4096];

    private volatile List<BaseResult> bases = List.of();
    private volatile List<StructureResult> structures = List.of();

    // requests made by modules during the current tick
    private boolean requested;
    private int reqRadius;
    private int reqBudgetMs;
    private boolean reqTunnels;
    private boolean reqAuto;
    private double clusterScale = 40;
    private int clusterMinConf = 30;

    // state
    private ClientWorld lastWorld;
    private boolean paused;
    private boolean rebuildQueue = true;
    private boolean dirty;
    private boolean announce = true;
    private int tick;
    private int lastPcx = Integer.MIN_VALUE;
    private int lastPcz = Integer.MIN_VALUE;
    private int lastRadius = -1;

    // current chunk job
    private ChunkStats job;
    private WorldChunk jobChunk;
    private long jobKey;
    private int jobSection;

    // progress
    private int progressTotal;
    private int progressDone;
    private int notLoaded;
    private boolean scanning;

    // waypoint the user picked in the results list
    private boolean hasTarget;
    private double targetX;
    private double targetY;
    private double targetZ;
    private String targetTitle = "";

    private ScanService() {}

    // ------------------------------------------------------------------ module API

    /** Called every tick by each enabled module that needs scanning. */
    public void request(int radiusChunks, int budgetMs, boolean tunnels, boolean auto) {
        requested = true;
        reqRadius = Math.max(reqRadius, radiusChunks);
        reqBudgetMs = Math.max(reqBudgetMs, budgetMs);
        reqTunnels |= tunnels;
        reqAuto |= auto;
    }

    public void setClusterParams(double scale, int minConfidence) {
        if (scale != clusterScale || minConfidence != clusterMinConf) {
            clusterScale = scale;
            clusterMinConf = minConfidence;
            dirty = true;
        }
    }

    public List<BaseResult> bases() { return bases; }
    public List<StructureResult> structures() { return structures; }
    public boolean isScanning() { return scanning; }
    public int progressDone() { return progressDone; }
    public int progressTotal() { return progressTotal; }
    public int notLoadedChunks() { return notLoaded; }

    public float progress() {
        return progressTotal <= 0 ? 1f : Math.min(1f, progressDone / (float) progressTotal);
    }

    public String statusText() {
        if (paused) return "Paused (results cleared) - press Rescan";
        String s = scanning
                ? "Scanning " + progressDone + "/" + progressTotal + " chunks (" + Math.round(progress() * 100) + "%)"
                : "Scan complete: " + progressDone + " chunks analysed";
        if (notLoaded > 0) {
            s += "  |  " + notLoaded + " chunks in range are not loaded (server view distance limit)";
        }
        return s;
    }

    /** Throw away everything and scan again. */
    public void rescan() {
        resetData();
        paused = false;
        rebuildQueue = true;
        announce = true;
    }

    /** Remove all results and stop scanning until {@link #rescan()} or {@link #resume()} is called. */
    public void clear() {
        resetData();
        paused = true;
    }

    public void resume() {
        if (paused) {
            paused = false;
            rebuildQueue = true;
            announce = true;
        }
    }

    /** Call when a module is turned off; frees everything when no module needs the data any more. */
    public void releaseIfUnused(boolean anyModuleEnabled) {
        if (!anyModuleEnabled) {
            resetData();
            paused = false;
            hasTarget = false;
        }
    }

    // ------------------------------------------------------------------ waypoint target

    public void setTarget(ScanMarker m) {
        hasTarget = true;
        targetX = m.centerX();
        targetY = m.centerY();
        targetZ = m.centerZ();
        targetTitle = m.title();
        MonClient.notify("Waypoint set: " + m.title() + " at " + (int) targetX + " " + (int) targetY + " " + (int) targetZ);
    }

    public void clearTarget() { hasTarget = false; }
    public boolean hasTarget() { return hasTarget; }
    public double targetX() { return targetX; }
    public double targetY() { return targetY; }
    public double targetZ() { return targetZ; }
    public String targetTitle() { return targetTitle; }

    // ------------------------------------------------------------------ tick

    public void tick(MinecraftClient mc) {
        boolean active = requested;
        int radius = reqRadius;
        int budgetMs = Math.max(1, reqBudgetMs);
        boolean tunnels = reqTunnels;
        boolean auto = reqAuto;
        requested = false;
        reqRadius = 0;
        reqBudgetMs = 0;
        reqTunnels = false;
        reqAuto = false;

        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) return;
        if (world != lastWorld) {
            resetData();
            lastWorld = world;
            rebuildQueue = true;
            hasTarget = false;
        }
        if (hasTarget) {
            double dx = player.getX() - targetX;
            double dz = player.getZ() - targetZ;
            if (dx * dx + dz * dz < 8 * 8) {
                hasTarget = false;
                MonClient.notify("Arrived at " + targetTitle.toLowerCase());
            }
        }
        if (!active || paused) return;

        tick++;
        int pcx = Math.floorDiv((int) Math.floor(player.getX()), 16);
        int pcz = Math.floorDiv((int) Math.floor(player.getZ()), 16);
        boolean moved = pcx != lastPcx || pcz != lastPcz;
        boolean periodic = auto && tick % 40 == 0;
        if (rebuildQueue || (auto && (moved || radius != lastRadius)) || periodic) {
            buildQueue(world, pcx, pcz, radius);
            lastPcx = pcx;
            lastPcz = pcz;
            lastRadius = radius;
            rebuildQueue = false;
        }

        runBudget(world, budgetMs * 1_000_000L, tunnels);

        boolean idle = queue.isEmpty() && job == null;
        if (dirty && (idle || tick % 10 == 0)) {
            recluster(pcx, pcz, radius);
        }
        boolean nowScanning = !idle;
        if (scanning && !nowScanning && announce && progressDone > 0) {
            announce = false;
            MonClient.notify("Scan complete: " + bases.size() + " potential base(s), " + structures.size()
                    + " structure(s)" + (notLoaded > 0 ? " - " + notLoaded + " chunks not loaded" : ""));
        }
        scanning = nowScanning;
    }

    // ------------------------------------------------------------------ internals

    private void resetData() {
        results.clear();
        scanned.clear();
        queue.clear();
        job = null;
        jobChunk = null;
        bases = List.of();
        structures = List.of();
        progressDone = 0;
        progressTotal = 0;
        notLoaded = 0;
        scanning = false;
        dirty = false;
        lastPcx = Integer.MIN_VALUE;
        lastPcz = Integer.MIN_VALUE;
    }

    private void buildQueue(ClientWorld world, int pcx, int pcz, int radius) {
        List<long[]> list = new ArrayList<>();
        int total = 0;
        int loaded = 0;
        int done = 0;
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r2) continue;
                total++;
                int cx = pcx + dx;
                int cz = pcz + dz;
                if (world.getChunkManager().getWorldChunk(cx, cz) == null) continue;
                loaded++;
                long key = BaseDetector.key(cx, cz);
                if (scanned.contains(key)) {
                    done++;
                    continue;
                }
                list.add(new long[]{d2, key});
            }
        }
        list.sort((a, b) -> Long.compare(a[0], b[0]));
        queue.clear();
        for (long[] e : list) queue.add(e[1]);
        progressTotal = loaded;
        progressDone = done;
        notLoaded = total - loaded;
    }

    private void runBudget(ClientWorld world, long budgetNs, boolean tunnels) {
        long deadline = System.nanoTime() + budgetNs;
        while (true) {
            if (job == null) {
                Long key = queue.pollFirst();
                if (key == null) return;
                if (scanned.contains(key)) continue;
                WorldChunk c = world.getChunkManager().getWorldChunk(BaseDetector.keyX(key), BaseDetector.keyZ(key));
                if (c == null) continue;
                job = new ChunkStats(BaseDetector.keyX(key), BaseDetector.keyZ(key));
                jobChunk = c;
                jobKey = key;
                jobSection = 0;
            }
            ChunkSection[] sections = jobChunk.getSectionArray();
            int bottom = jobChunk.getBottomY();
            while (jobSection < sections.length) {
                ChunkSection section = sections[jobSection];
                if (section != null && !section.isEmpty()) {
                    readSection(section);
                    SectionAnalyzer.analyze(sectionTypes, job.cx * 16, bottom + jobSection * 16, job.cz * 16, job, tunnels);
                }
                jobSection++;
                if (System.nanoTime() >= deadline) break;
            }
            if (jobSection >= sections.length) {
                if (job.relevant()) results.put(jobKey, job);
                scanned.add(jobKey);
                progressDone++;
                dirty = true;
                job = null;
                jobChunk = null;
            }
            if (System.nanoTime() >= deadline) return;
        }
    }

    private void readSection(ChunkSection section) {
        int i = 0;
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    sectionTypes[i++] = typeOf(section.getBlockState(x, y, z));
                }
            }
        }
    }

    private byte typeOf(BlockState state) {
        if (state.isAir()) return (byte) BlockClass.AIR;
        Block block = state.getBlock();
        Byte cached = blockCache.get(block);
        if (cached == null) {
            String path = Registries.BLOCK.getId(block).getPath();
            cached = (byte) BlockClass.classify(path);
            blockCache.put(block, cached);
        }
        return cached;
    }

    private void recluster(int pcx, int pcz, int radius) {
        dirty = false;
        prune(pcx, pcz, radius);
        bases = List.copyOf(BaseDetector.findBases(results, clusterScale, clusterMinConf));
        structures = List.copyOf(BaseDetector.findStructures(results));
    }

    /** Keeps memory bounded: forget chunks that are far away once the cache gets large. */
    private void prune(int pcx, int pcz, int radius) {
        if (results.size() + scanned.size() < MAX_CACHED_CHUNKS) return;
        int limit = Math.max(radius * 2, 32);
        Iterator<Long> it = scanned.iterator();
        while (it.hasNext()) {
            long k = it.next();
            if (Math.abs(BaseDetector.keyX(k) - pcx) > limit || Math.abs(BaseDetector.keyZ(k) - pcz) > limit) {
                it.remove();
                results.remove(k);
            }
        }
    }
}
