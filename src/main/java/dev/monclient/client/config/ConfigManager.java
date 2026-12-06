package dev.monclient.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.monclient.client.core.MonClient;
import dev.monclient.client.module.Module;
import dev.monclient.client.module.ModuleManager;
import dev.monclient.client.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Handles JSON profiles in {@code <config>/monclient/}.
 *
 * <pre>
 * monclient/client.json            active profile name
 * monclient/profiles/NAME.json     profile (all modules, settings, GUI panel positions)
 * monclient/backups/               rolling backups (last 10 per profile)
 * monclient/exports/               exported profiles and modules
 * monclient/imports/               drop files here for /mon profile import
 * </pre>
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final long AUTOSAVE_DELAY_MS = 2000;
    private static final int MAX_BACKUPS = 10;

    public record PanelState(int x, int y, boolean collapsed) {}

    private static final Map<String, PanelState> PANELS = new HashMap<>();

    private static Path root;
    private static Path profilesDir;
    private static Path backupsDir;
    private static Path exportsDir;
    private static Path importsDir;
    private static String activeProfile = "default";
    private static boolean dirty;
    private static long dirtyAt;
    private static boolean loading;
    private static boolean sessionBackupDone;

    private ConfigManager() {}

    // ------------------------------------------------------------------ lifecycle

    public static void init() {
        root = FabricLoader.getInstance().getConfigDir().resolve("monclient");
        profilesDir = root.resolve("profiles");
        backupsDir = root.resolve("backups");
        exportsDir = root.resolve("exports");
        importsDir = root.resolve("imports");
        try {
            Files.createDirectories(profilesDir);
            Files.createDirectories(backupsDir);
            Files.createDirectories(exportsDir);
            Files.createDirectories(importsDir);
        } catch (IOException e) {
            MonClient.LOGGER.error("Could not create config directories", e);
        }

        JsonObject client = readJson(root.resolve("client.json"));
        if (client != null && client.has("activeProfile") && client.get("activeProfile").isJsonPrimitive()) {
            String n = client.get("activeProfile").getAsString();
            if (isValidName(n)) activeProfile = n;
        }

        if (!loadProfile(activeProfile)) {
            // First launch (or unreadable profile): keep defaults and write them out.
            activeProfile = "default";
            saveNow();
        }
        Setting.setChangeListener(ConfigManager::markDirty);
    }

    /** Called every client tick: writes the profile shortly after the last change. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - dirtyAt >= AUTOSAVE_DELAY_MS) saveNow();
    }

    public static void markDirty() {
        if (loading) return;
        if (!dirty) dirtyAt = System.currentTimeMillis();
        dirty = true;
    }

    public static void saveNow() {
        dirty = false;
        if (root == null) return;
        try {
            writeProfile(activeProfile, buildProfileJson());
            writeClientJson();
        } catch (IOException e) {
            MonClient.LOGGER.error("Failed to save profile {}", activeProfile, e);
        }
    }

    // ------------------------------------------------------------------ profiles

    public static String getActiveProfile() { return activeProfile; }

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static List<String> listProfiles() {
        List<String> names = new ArrayList<>();
        if (profilesDir == null) return names;
        try (Stream<Path> s = Files.list(profilesDir)) {
            s.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .filter(ConfigManager::isValidName)
                    .forEach(names::add);
        } catch (IOException e) {
            MonClient.LOGGER.warn("Could not list profiles", e);
        }
        Collections.sort(names);
        return names;
    }

    /** Saves the current state into a (new or existing) profile and makes it active. */
    public static boolean saveProfileAs(String name) {
        if (!isValidName(name)) return false;
        try {
            activeProfile = name;
            writeProfile(name, buildProfileJson());
            writeClientJson();
            dirty = false;
            return true;
        } catch (IOException e) {
            MonClient.LOGGER.error("Failed to save profile {}", name, e);
            return false;
        }
    }

    /** Switches to another profile. The current one is saved first. */
    public static boolean switchProfile(String name) {
        if (!isValidName(name) || !Files.exists(profilesDir.resolve(name + ".json"))) return false;
        saveNow();
        return loadProfile(name);
    }

    public static boolean deleteProfile(String name) {
        if (!isValidName(name) || name.equals(activeProfile)) return false;
        try {
            return Files.deleteIfExists(profilesDir.resolve(name + ".json"));
        } catch (IOException e) {
            MonClient.LOGGER.warn("Could not delete profile {}", name, e);
            return false;
        }
    }

    public static boolean loadProfile(String name) {
        Path path = profilesDir.resolve(name + ".json");
        JsonObject json = readJson(path);
        if (json == null) return false;
        json = ConfigMigrator.migrate(json);

        loading = true;
        try {
            for (Module m : ModuleManager.INSTANCE.all()) m.resetToDefaults();

            JsonObject mods = json.getAsJsonObject("modules");
            for (Module m : ModuleManager.INSTANCE.all()) {
                JsonElement e = mods.get(m.getId());
                if (e != null && e.isJsonObject()) m.fromJson(e.getAsJsonObject());
            }

            PANELS.clear();
            JsonObject panels = json.getAsJsonObject("panels");
            for (Map.Entry<String, JsonElement> entry : panels.entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                JsonObject p = entry.getValue().getAsJsonObject();
                try {
                    PANELS.put(entry.getKey(), new PanelState(
                            p.get("x").getAsInt(), p.get("y").getAsInt(),
                            p.has("collapsed") && p.get("collapsed").getAsBoolean()));
                } catch (RuntimeException ignored) {
                    // skip malformed panel entry
                }
            }
        } finally {
            loading = false;
        }
        activeProfile = name;
        try {
            writeClientJson();
        } catch (IOException e) {
            MonClient.LOGGER.warn("Could not write client.json", e);
        }
        return true;
    }

    /** Resets every module and GUI position to defaults (a backup is made first). */
    public static void resetAll() {
        backup(activeProfile, true);
        loading = true;
        try {
            for (Module m : ModuleManager.INSTANCE.all()) m.resetToDefaults();
            PANELS.clear();
        } finally {
            loading = false;
        }
        saveNow();
    }

    // ------------------------------------------------------------------ import / export

    public static Path exportProfile(String name) throws IOException {
        if (!isValidName(name)) throw new IOException("Invalid profile name");
        if (name.equals(activeProfile)) saveNow();
        Path src = profilesDir.resolve(name + ".json");
        if (!Files.exists(src)) throw new IOException("Profile does not exist: " + name);
        Path dst = exportsDir.resolve(name + ".json");
        Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
        return dst;
    }

    /** Imports {@code imports/<file>.json} as a profile of the same name and activates it. */
    public static String importProfile(String file) throws IOException {
        if (!isValidName(file)) throw new IOException("Invalid file name (letters, digits, - and _ only)");
        Path src = importsDir.resolve(file + ".json");
        if (!Files.exists(src)) throw new IOException("File not found: " + src);
        JsonObject json = readJson(src);
        if (json == null) throw new IOException("File is not valid JSON");
        json = ConfigMigrator.migrate(json);
        if (!json.has("modules")) throw new IOException("File is not a MON CLIENT profile");
        saveNow();
        backup(file, true);
        writeProfile(file, json);
        if (!loadProfile(file)) throw new IOException("Imported profile could not be loaded");
        return file;
    }

    public static Path exportModule(Module module) throws IOException {
        Path dst = exportsDir.resolve("module-" + module.getId() + ".json");
        JsonObject wrapper = new JsonObject();
        wrapper.addProperty("version", ConfigMigrator.CURRENT);
        wrapper.addProperty("module", module.getId());
        wrapper.add("config", module.toJson());
        atomicWrite(dst, GSON.toJson(wrapper));
        return dst;
    }

    /** Imports {@code imports/module-<Id>.json}. */
    public static boolean importModule(Module module) throws IOException {
        Path src = importsDir.resolve("module-" + module.getId() + ".json");
        if (!Files.exists(src)) throw new IOException("File not found: " + src);
        JsonObject json = readJson(src);
        if (json == null || !json.has("config") || !json.get("config").isJsonObject()) {
            throw new IOException("Not a module export file");
        }
        module.fromJson(json.getAsJsonObject("config"));
        markDirty();
        return true;
    }

    public static Path getRoot() { return root; }
    public static Path getExportsDir() { return exportsDir; }
    public static Path getImportsDir() { return importsDir; }

    // ------------------------------------------------------------------ GUI panel state

    public static PanelState getPanel(String name) { return PANELS.get(name); }

    public static void setPanel(String name, int x, int y, boolean collapsed) {
        PANELS.put(name, new PanelState(x, y, collapsed));
        markDirty();
    }

    // ------------------------------------------------------------------ internals

    private static JsonObject buildProfileJson() {
        JsonObject o = new JsonObject();
        o.addProperty("version", ConfigMigrator.CURRENT);
        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.INSTANCE.all()) mods.add(m.getId(), m.toJson());
        o.add("modules", mods);
        JsonObject panels = new JsonObject();
        for (Map.Entry<String, PanelState> e : PANELS.entrySet()) {
            JsonObject p = new JsonObject();
            p.addProperty("x", e.getValue().x());
            p.addProperty("y", e.getValue().y());
            p.addProperty("collapsed", e.getValue().collapsed());
            panels.add(e.getKey(), p);
        }
        o.add("panels", panels);
        return o;
    }

    private static void writeProfile(String name, JsonObject json) throws IOException {
        backup(name, false);
        atomicWrite(profilesDir.resolve(name + ".json"), GSON.toJson(json));
    }

    private static void writeClientJson() throws IOException {
        JsonObject c = new JsonObject();
        c.addProperty("activeProfile", activeProfile);
        atomicWrite(root.resolve("client.json"), GSON.toJson(c));
    }

    /** One backup per session automatically, or on demand ({@code force}). */
    private static void backup(String name, boolean force) {
        if (!force && sessionBackupDone) return;
        Path src = profilesDir.resolve(name + ".json");
        if (!Files.exists(src)) return;
        try {
            String stamp = LocalDateTime.now().format(STAMP);
            Files.copy(src, backupsDir.resolve(name + "-" + stamp + ".json"), StandardCopyOption.REPLACE_EXISTING);
            sessionBackupDone = true;
            pruneBackups(name);
        } catch (IOException e) {
            MonClient.LOGGER.warn("Could not back up profile {}", name, e);
        }
    }

    private static void pruneBackups(String name) throws IOException {
        List<Path> mine = new ArrayList<>();
        try (Stream<Path> s = Files.list(backupsDir)) {
            s.filter(p -> p.getFileName().toString().startsWith(name + "-")).forEach(mine::add);
        }
        Collections.sort(mine);
        while (mine.size() > MAX_BACKUPS) Files.deleteIfExists(mine.remove(0));
    }

    private static void atomicWrite(Path target, String content) throws IOException {
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Reads a JSON object. Corrupt files are renamed to {@code .corrupt-<time>} and {@code null} is returned. */
    private static JsonObject readJson(Path path) {
        if (!Files.exists(path)) return null;
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            JsonElement e = JsonParser.parseString(text);
            if (e.isJsonObject()) return e.getAsJsonObject();
            throw new IllegalStateException("Top-level value is not an object");
        } catch (Exception ex) {
            MonClient.LOGGER.error("Config file {} is unreadable, moving it aside", path, ex);
            try {
                Files.move(path, path.resolveSibling(path.getFileName() + ".corrupt-" + System.currentTimeMillis()),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
            return null;
        }
    }
}
