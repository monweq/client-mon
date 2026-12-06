package dev.monclient.client.scan;

/** Natural (generated) structures the scanner can recognise from block signatures. */
public enum StructureKind {
    VILLAGE("VILLAGE"),
    MINESHAFT("ABANDONED MINESHAFT"),
    STRONGHOLD("STRONGHOLD"),
    ANCIENT_CITY("ANCIENT CITY"),
    TRIAL_CHAMBER("TRIAL CHAMBER"),
    END_CITY("END CITY"),
    OCEAN_MONUMENT("OCEAN MONUMENT"),
    NETHER_FORTRESS("NETHER FORTRESS"),
    BASTION("BASTION REMNANT"),
    DUNGEON("MOB SPAWNER");

    private final String label;

    StructureKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
