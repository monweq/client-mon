package dev.monclient.client.module.categories.exploration;

import dev.monclient.client.gui.BaseFinderScreen;
import dev.monclient.client.module.Category;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.setting.BoolSetting;
import dev.monclient.client.module.setting.ButtonSetting;
import dev.monclient.client.module.setting.ColorSetting;
import dev.monclient.client.module.setting.IntSetting;
import dev.monclient.client.scan.ScanService;
import net.minecraft.client.MinecraftClient;

/**
 * Recognises generated structures (villages, mineshafts, strongholds, ancient cities, trial chambers, end cities,
 * monuments, fortresses, bastions, spawners) from the blocks in loaded chunks and marks them.
 */
public final class ChunkScannerModule extends Module {
    public static ChunkScannerModule INSTANCE;

    public final IntSetting radius = add(new IntSetting("Scan Radius",
            "Radius in chunks. The server only sends chunks inside its view distance.", 12, 2, 32));
    public final IntSetting budget = add(new IntSetting("Time Budget (ms)",
            "Max milliseconds per tick spent scanning.", 2, 1, 10));
    public final BoolSetting showLabel = add(new BoolSetting("Floating Label", "Name, coordinates and distance.", true));
    public final BoolSetting showBeam = add(new BoolSetting("Beam", "Vertical beam visible from far away.", false));
    public final BoolSetting showProgress = add(new BoolSetting("Show Progress", "Show scan progress.", true));
    public final IntSetting maxLabels = add(new IntSetting("Max Markers", "Only draw this many nearest results.", 10, 1, 30));
    public final IntSetting labelDistance = add(new IntSetting("Marker Distance",
            "Hide markers farther than this many blocks (0 = unlimited).", 1000, 0, 5000));
    public final ColorSetting color = add(new ColorSetting("Color", "Marker colour.", 0xFFA78BFA));

    @SuppressWarnings("unused")
    private final ButtonSetting open = add(new ButtonSetting("Open Results",
            "Searchable list of results. Click one to set a waypoint.",
            () -> MinecraftClient.getInstance().setScreen(new BaseFinderScreen())));
    @SuppressWarnings("unused")
    private final ButtonSetting rescan = add(new ButtonSetting("Rescan",
            "Forget results and scan the loaded chunks again.", () -> ScanService.INSTANCE.rescan()));

    public ChunkScannerModule() {
        super("Chunk Scanner", "Identifies generated structures such as villages, mineshafts and strongholds in loaded chunks.",
                Category.EXPLORATION);
        INSTANCE = this;
    }

    @Override
    protected void onEnable() {
        ScanService.INSTANCE.resume();
    }

    @Override
    protected void onDisable() {
        ScanService.INSTANCE.releaseIfUnused(BaseFinderModule.INSTANCE != null && BaseFinderModule.INSTANCE.isEnabled());
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ScanService.INSTANCE.request(radius.val(), budget.val(), false, true);
    }

    @Override
    public String getArrayListInfo() {
        ScanService s = ScanService.INSTANCE;
        return s.isScanning() ? Math.round(s.progress() * 100) + "%" : s.structures().size() + " found";
    }
}
