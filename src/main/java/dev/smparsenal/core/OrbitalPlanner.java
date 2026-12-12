package dev.smparsenal.core;

import java.util.function.DoubleSupplier;

/** Orbital Cannons placement maths (no Minecraft dependency). */
public final class OrbitalPlanner {
    private OrbitalPlanner() {}

    /** Smallest allowed column-centre distance so that the corners of a (2h+1)x(2h+1) TNT block stay outside the safety radius. */
    public static double minCenterRadius(double safetyRadius, int half) {
        return safetyRadius + Math.sqrt(2.0) * half + 1.0e-3;
    }

    /** Area-uniform random point in the annulus [rMin, rMax]. Returns {dx, dz}. */
    public static double[] sampleOffset(DoubleSupplier uniform01, double rMin, double rMax) {
        double u = uniform01.getAsDouble();
        double r = Math.sqrt(u * (rMax * rMax - rMin * rMin) + rMin * rMin);
        double t = uniform01.getAsDouble() * 2.0 * Math.PI;
        return new double[]{Math.cos(t) * r, Math.sin(t) * r};
    }

    /** Levels at y = maxY - k*spacing for every k with y >= minY (maxY inclusive build limit). */
    public static int levelCount(int minY, int maxY, int spacing) {
        return (maxY - minY) / spacing + 1;
    }
}
