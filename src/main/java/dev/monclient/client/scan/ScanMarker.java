package dev.monclient.client.scan;

/** Anything the scanner can place a waypoint on. */
public interface ScanMarker {
    String title();
    String detail();
    int confidence();
    int minX();
    int minY();
    int minZ();
    int maxX();
    int maxY();
    int maxZ();

    default double centerX() { return (minX() + maxX() + 1) / 2.0; }
    default double centerY() { return (minY() + maxY() + 1) / 2.0; }
    default double centerZ() { return (minZ() + maxZ() + 1) / 2.0; }
}
