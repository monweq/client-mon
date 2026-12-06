package dev.monclient.client.scan;

/** A recognised natural structure. Block bounds are inclusive. */
public record StructureResult(StructureKind kind, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                              int confidence, int chunkCount) implements ScanMarker {
    @Override
    public String title() {
        return kind.label();
    }

    @Override
    public String detail() {
        return chunkCount + (chunkCount == 1 ? " chunk" : " chunks") + " with matching blocks";
    }
}
