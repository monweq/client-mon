package dev.monclient.client.module.categories.exploration;

import dev.monclient.client.gui.BaseFinderScreen;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.ButtonSetting;
import dev.monclient.client.module.setting.ColorSetting;
import dev.monclient.client.module.setting.EnumSetting;
import dev.monclient.client.module.setting.IntSetting;
import dev.monclient.client.scan.ScanService;
import net.minecraft.client.MinecraftClient;

/**
 * Analyses the chunks that are already loaded on your client for signs of player-built structures and marks
 * them in the world. Uses only block data the server has sent; it cannot see anything the server hides
 * (anti-xray) or chunks outside the server's view distance.
 */
public final class BaseFinderModule extends Module {
    public static BaseFinderModule INSTANCE;

    public enum Sensitivity {
        LOW(60), MEDIUM(40), HIGH(22);

        final double scale;

        Sensitivity(double scale) {
            this.scale = scale;
        }
    }

    public final IntSetting radius = add(new IntSetting("Scan Radius",
            "Radius in chunks. The server only sends chunks inside its view distance.", 12, 2, 32));
    public final EnumSetting<Sensitivity> sensitivity = add(new EnumSetting<>("Sensitivity",
            "How much evidence is needed. High finds small cabins but may flag more false positives.",
            Sensitivity.MEDIUM));
    public final IntSetting minConfidence = add(new IntSetting("Min Confidence",
            "Hide results below this confidence (%).", 30, 10, 95));
    public final BoolSetting tunnels = add(new BoolSetting("Detect Tunnels",
            "Also count long straight 1x2 tunnels (strip mines). Needs a Rescan to apply.", true));
    public final BoolSetting autoScan = add(new BoolSetting("Auto Scan",
            "Keep scanning newly loaded chunks as you move.", true));
    public final IntSetting budget = add(new IntSetting("Time Budget (ms)",
            "Max milliseconds per tick spent scanning. Lower = smoother, slower scan.", 2, 1, 10));
    public final BoolSetting showLabel = add(new BoolSetting("Floating Label",
            "POTENTIAL BASE label with coordinates and confidence.", true));
    public final BoolSetting showBox = add(new BoolSetting("Bounding Box",
            "Outline the detected structure (drawn through walls).", true));
    public final BoolSetting showBeam = add(new BoolSetting("Beam",
            "Vertical beam visible from far away.", true));
    public final BoolSetting showProgress = add(new BoolSetting("Show Progress",
            "Show scan progress while scanning.", true));
    public final IntSetting maxLabels = add(new IntSetting("Max Markers",
            "Only draw this many nearest results at once.", 8, 1, 30));
    public final IntSetting labelDistance = add(new IntSetting("Marker Distance",
            "Hide markers farther than this many blocks (0 = unlimited).", 800, 0, 5000));
    public final IntSetting boxDistance = add(new IntSetting("Box Distance",
            "Only draw outlines closer than this many blocks.", 250, 16, 2000));
    public final ColorSetting color = add(new ColorSetting("Color", "Marker colour.", 0xFF3B82F6));

    @SuppressWarnings("unused")
    private final ButtonSetting open = add(new ButtonSetting("Open Results",
            "Searchable list of results. Click one to set a waypoint.",
            () -> MinecraftClient.getInstance().setScreen(new BaseFinderScreen())));
    @SuppressWarnings("unused")
    private final ButtonSetting rescan = add(new ButtonSetting("Rescan",
            "Forget results and scan the loaded chunks again.", () -> ScanService.INSTANCE.rescan()));
    @SuppressWarnings("unused")
    private final ButtonSetting clear = add(new ButtonSetting("Clear Results",
            "Remove all results and the waypoint. Scanning stays paused until Rescan.",
            () -> {
                ScanService.INSTANCE.clear();
                ScanService.INSTANCE.clearTarget();
            }));

    public BaseFinderModule() {
        super("Base Finder", "Finds likely player-built bases in loaded chunks and marks them in the world.",
                Category.EXPLORATION);
        INSTANCE = this;
    }

    @Override
    protected void onEnable() {
        ScanService.INSTANCE.resume();
    }

    @Override
    protected void onDisable() {
        ScanService.INSTANCE.releaseIfUnused(ChunkScannerModule.INSTANCE != null && ChunkScannerModule.INSTANCE.isEnabled());
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ScanService s = ScanService.INSTANCE;
        s.request(radius.val(), budget.val(), tunnels.on(), autoScan.on());
        s.setClusterParams(sensitivity.get().scale, minConfidence.val());
    }

    @Override
    public String getArrayListInfo() {
        ScanService s = ScanService.INSTANCE;
        return s.isScanning() ? Math.round(s.progress() * 100) + "%" : s.bases().size() + " found";
    }
}
