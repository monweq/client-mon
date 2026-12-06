package dev.monclient.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Projects world positions onto the scaled GUI surface using the local player's eye position and view angles.
 * Used for 2D overlays (labels, beams, outlines) that must stay visible through terrain.
 * Assumes first-person view.
 */
public final class Projector {
    public static final double NEAR = 0.05;

    private double ex;
    private double ey;
    private double ez;
    private double fx;
    private double fy;
    private double fz;
    private double rx;
    private double rz;
    private double ux;
    private double uy;
    private double uz;
    private double tanHalf;
    private double aspect;
    private int w;
    private int h;
    private final double[] scratchA = new double[2];
    private final double[] scratchB = new double[2];

    public int width() { return w; }
    public int height() { return h; }
    public double eyeX() { return ex; }
    public double eyeY() { return ey; }
    public double eyeZ() { return ez; }

    public boolean setup(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.getWindow() == null) return false;
        Vec3d eye = p.getEyePos();
        ex = eye.x;
        ey = eye.y;
        ez = eye.z;
        double yaw = Math.toRadians(p.getYaw());
        double pitch = Math.toRadians(p.getPitch());
        double sy = Math.sin(yaw);
        double cy = Math.cos(yaw);
        double sp = Math.sin(pitch);
        double cp = Math.cos(pitch);
        fx = -sy * cp;
        fy = -sp;
        fz = cy * cp;
        rx = -cy;
        rz = -sy;
        // up = right x forward (right.y == 0)
        ux = -rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy;
        w = mc.getWindow().getScaledWidth();
        h = mc.getWindow().getScaledHeight();
        aspect = h == 0 ? 1 : (double) w / h;
        double fov = mc.options.getFov().getValue();
        tanHalf = Math.tan(Math.toRadians(fov) / 2.0);
        return w > 0 && h > 0;
    }

    /** Camera-space coordinates: out[0]=right, out[1]=up, out[2]=forward. */
    public void toCamera(double x, double y, double z, double[] out) {
        double dx = x - ex;
        double dy = y - ey;
        double dz = z - ez;
        out[0] = dx * rx + dz * rz;
        out[1] = dx * ux + dy * uy + dz * uz;
        out[2] = dx * fx + dy * fy + dz * fz;
    }

    /** Projects a point; returns false if it is behind the camera. out = {screenX, screenY}. */
    public boolean project(double x, double y, double z, double[] out) {
        double dx = x - ex;
        double dy = y - ey;
        double dz = z - ez;
        double cz = dx * fx + dy * fy + dz * fz;
        if (cz < NEAR) return false;
        double cx = dx * rx + dz * rz;
        double cyv = dx * ux + dy * uy + dz * uz;
        out[0] = w / 2.0 + (cx / (cz * tanHalf * aspect)) * (w / 2.0);
        out[1] = h / 2.0 - (cyv / (cz * tanHalf)) * (h / 2.0);
        return true;
    }

    /** Projects a 3D segment, clipping it to the camera's near plane. out = {x1, y1, x2, y2}. */
    public boolean projectSegment(double x1, double y1, double z1, double x2, double y2, double z2, double[] out) {
        double c1 = (x1 - ex) * fx + (y1 - ey) * fy + (z1 - ez) * fz;
        double c2 = (x2 - ex) * fx + (y2 - ey) * fy + (z2 - ez) * fz;
        if (c1 < NEAR && c2 < NEAR) return false;
        if (c1 < NEAR) {
            double t = (NEAR - c1) / (c2 - c1);
            x1 += (x2 - x1) * t;
            y1 += (y2 - y1) * t;
            z1 += (z2 - z1) * t;
        } else if (c2 < NEAR) {
            double t = (NEAR - c2) / (c1 - c2);
            x2 += (x1 - x2) * t;
            y2 += (y1 - y2) * t;
            z2 += (z1 - z2) * t;
        }
        if (!project(x1, y1, z1, scratchA) || !project(x2, y2, z2, scratchB)) return false;
        out[0] = scratchA[0];
        out[1] = scratchA[1];
        out[2] = scratchB[0];
        out[3] = scratchB[1];
        return true;
    }
}
