package dev.monclient.client.scan;

/** A detected potential base. Block bounds are inclusive. */
public record BaseResult(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         int confidence, int chunkCount, String title, String detail) implements ScanMarker {
}
