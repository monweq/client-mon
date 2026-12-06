package dev.monclient.client.scan;

import java.util.Set;

/**
 * Classifies blocks (by registry path, e.g. {@code "oak_planks"}) into detection categories.
 * Contains no Minecraft imports so the heuristics can be unit tested.
 *
 * <p>Natural-terrain blocks are {@link #STONE} / {@link #OTHER} and never add to a score.
 * The {@code BELL..BASTION} entries are "structure signatures": blocks that mainly occur in
 * generated structures and are used to <em>reduce</em> confidence for natural structures.
 */
public final class BlockClass {
    public static final int AIR = 0;
    public static final int STONE = 1;      // natural solid (used for tunnel walls)
    public static final int OTHER = 2;      // ignored
    public static final int CONTAINER = 3;
    public static final int CRAFTING = 4;
    public static final int BED = 5;
    public static final int DOOR = 6;
    public static final int BUILDING = 7;
    public static final int GLASS = 8;
    public static final int REDSTONE = 9;
    public static final int LIGHT = 10;
    public static final int DECOR = 11;
    public static final int VALUABLE = 12;
    public static final int RAIL = 13;
    public static final int FARM = 14;
    public static final int OBSIDIAN = 15;
    // signatures of natural structures
    public static final int BELL = 16;
    public static final int HAY = 17;
    public static final int PATH = 18;
    public static final int COBWEB = 19;
    public static final int STRONGHOLD = 20;
    public static final int SCULK = 21;
    public static final int TRIAL = 22;
    public static final int SPAWNER = 23;
    public static final int PURPUR = 24;
    public static final int PRISMARINE = 25;
    public static final int FORTRESS = 26;
    public static final int BASTION = 27;
    public static final int COUNT = 28;

    /** First and last category that contributes to the "player built" score. */
    public static final int FIRST_SCORED = CONTAINER;
    public static final int LAST_SCORED = OBSIDIAN;

    public static final double TUNNEL_WEIGHT = 1.0;
    public static final int TUNNEL_CAP = 10;

    private static final double[] WEIGHT = new double[COUNT];
    private static final int[] CAP = new int[COUNT];
    private static final String[] NAME = new String[COUNT];

    private static void w(int type, double weight, int cap, String name) {
        WEIGHT[type] = weight;
        CAP[type] = cap;
        NAME[type] = name;
    }

    static {
        w(CONTAINER, 5.0, 12, "storage blocks");
        w(CRAFTING, 3.0, 8, "workstations");
        w(BED, 2.0, 6, "beds");
        w(DOOR, 1.2, 16, "doors/gates");
        w(BUILDING, 0.12, 150, "building blocks");
        w(GLASS, 0.3, 80, "glass");
        w(REDSTONE, 2.0, 12, "redstone parts");
        w(LIGHT, 0.5, 30, "torches/lights");
        w(DECOR, 0.5, 40, "decor");
        w(VALUABLE, 4.0, 10, "valuable blocks");
        w(RAIL, 0.15, 60, "rails");
        w(FARM, 0.3, 60, "crops");
        w(OBSIDIAN, 0.15, 60, "obsidian");
    }

    private static final Set<String> STONE_SET = Set.of(
            "stone", "granite", "diorite", "andesite", "deepslate", "tuff", "dirt", "coarse_dirt", "gravel",
            "netherrack", "basalt", "blackstone", "end_stone", "calcite", "dripstone_block", "cobblestone",
            "mossy_cobblestone", "smooth_basalt", "ancient_debris", "sandstone", "red_sandstone", "terracotta");

    private BlockClass() {}

    public static double weight(int type) { return WEIGHT[type]; }
    public static int cap(int type) { return CAP[type]; }
    public static String name(int type) { return NAME[type]; }

    /** True if blocks of this category extend the bounding box shown for a base. */
    public static boolean growsBase(int type) {
        return type >= FIRST_SCORED && type <= LAST_SCORED && type != RAIL && type != OBSIDIAN && type != FARM;
    }

    public static boolean isSignature(int type) {
        return type >= BELL && type <= BASTION;
    }

    public static int classify(String p) {
        switch (p) {
            case "air": case "cave_air": case "void_air": return AIR;
            case "bell": return BELL;
            case "hay_block": return HAY;
            case "dirt_path": return PATH;
            case "cobweb": return COBWEB;
            case "end_portal_frame": return STRONGHOLD;
            case "spawner": return SPAWNER;
            case "trial_spawner": case "vault": return TRIAL;
            case "sculk_shrieker": case "sculk_catalyst": case "reinforced_deepslate": return SCULK;
            case "gilded_blackstone": return BASTION;
            case "nether_brick_fence": return FORTRESS;
            case "chest": case "trapped_chest": case "barrel": case "ender_chest": case "shulker_box":
                return CONTAINER;
            case "crafting_table": case "furnace": case "blast_furnace": case "smoker": case "enchanting_table":
            case "brewing_stand": case "anvil": case "chipped_anvil": case "damaged_anvil": case "grindstone":
            case "smithing_table": case "stonecutter": case "loom": case "cartography_table":
            case "fletching_table": case "lectern": case "composter":
                return CRAFTING;
            case "repeater": case "comparator": case "observer": case "piston": case "sticky_piston":
            case "hopper": case "dropper": case "dispenser": case "redstone_lamp": case "note_block":
            case "daylight_sensor": case "target": case "tnt": case "lever": case "slime_block":
            case "honey_block": case "crafter": case "redstone_wire": case "redstone_torch":
            case "redstone_wall_torch":
                return REDSTONE;
            case "torch": case "wall_torch": case "soul_torch": case "soul_wall_torch": case "lantern":
            case "soul_lantern": case "sea_lantern": case "end_rod": case "campfire": case "soul_campfire":
                return LIGHT;
            case "beacon": case "netherite_block": case "diamond_block": case "emerald_block": case "iron_block":
            case "lapis_block": case "redstone_block": case "gold_block": case "conduit":
                return VALUABLE;
            case "rail": case "powered_rail": case "detector_rail": case "activator_rail": return RAIL;
            case "farmland": case "wheat": case "carrots": case "potatoes": case "beetroots":
            case "melon_stem": case "pumpkin_stem": case "attached_melon_stem": case "attached_pumpkin_stem":
                return FARM;
            case "obsidian": case "crying_obsidian": return OBSIDIAN;
            case "bookshelf": case "chiseled_bookshelf": case "jukebox": case "ladder": case "scaffolding":
            case "lightning_rod": case "iron_bars": case "chain": case "cake": case "lodestone":
            case "respawn_anchor": case "flower_pot":
                return DECOR;
            case "glass": case "tinted_glass": case "glass_pane": return GLASS;
            default: break;
        }
        if (STONE_SET.contains(p) || p.endsWith("_ore")) return STONE;
        if (p.startsWith("infested_")) return STRONGHOLD;
        if (p.endsWith("_shulker_box")) return CONTAINER;
        if (p.endsWith("_bed")) return BED;
        if (p.endsWith("_door") || p.endsWith("_trapdoor") || p.endsWith("_fence_gate")) return DOOR;
        if (p.endsWith("_stained_glass") || p.endsWith("_stained_glass_pane")) return GLASS;
        if (p.endsWith("candle") || p.endsWith("_froglight")) return LIGHT;
        if (p.startsWith("prismarine") || p.startsWith("dark_prismarine")) return PRISMARINE;
        if (p.startsWith("purpur") || p.startsWith("end_stone_brick")) return PURPUR;
        if (p.startsWith("potted_") || p.endsWith("_sign") || p.endsWith("_hanging_sign") || p.endsWith("_banner")
                || (p.endsWith("_carpet") && !p.equals("moss_carpet") && !p.equals("pale_moss_carpet"))) {
            return DECOR;
        }
        // Blocks that mostly belong to generated structures: never count them as player building material.
        if (p.contains("deepslate") || p.contains("blackstone") || p.contains("basalt") || p.contains("tuff")
                || p.contains("nether_brick") || p.contains("sculk")) {
            return OTHER;
        }
        if (p.endsWith("_planks") || p.endsWith("_stairs") || p.endsWith("_slab") || p.endsWith("_wall")
                || p.endsWith("_bricks") || p.equals("bricks") || p.endsWith("_concrete")
                || p.endsWith("_glazed_terracotta") || p.endsWith("_wool") || p.endsWith("_wood")
                || p.startsWith("stripped_") || p.startsWith("smooth_") || p.startsWith("polished_")
                || p.startsWith("cut_") || p.startsWith("chiseled_") || p.startsWith("waxed_")
                || p.equals("quartz_block") || p.equals("quartz_pillar") || p.equals("bamboo_mosaic")
                || p.equals("packed_mud")) {
            return BUILDING;
        }
        return OTHER;
    }
}
