package dev.smparsenal.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Nuke Horn formation maths (no Minecraft dependency).
 *
 * Existing design (previous datapack): {@code baseRings} concentric rings evenly spaced between {@code innerRadius}
 * and {@code baseOuterRadius}, each ring holding round(tntPerBlock * radius) evenly spaced TNT.
 * This version appends {@code extraRings} further rings OUTSIDE the existing ones at the same radial spacing,
 * so every pre-existing ring keeps its exact radius and TNT count and the safety radius is untouched.
 */
public final class NukeGeometry {
    private NukeGeometry() {}

    public record Ring(double radius, int count) {}

    public static List<Ring> rings(double innerRadius, double baseOuterRadius, int baseRings,
                                   int extraRings, double tntPerBlock) {
        if (baseRings < 2) throw new IllegalArgumentException("baseRings must be >= 2");
        double spacing = (baseOuterRadius - innerRadius) / (baseRings - 1);
        int total = baseRings + Math.max(0, extraRings);
        List<Ring> out = new ArrayList<>(total);
        for (int i = 0; i < total; i++) {
            double r = innerRadius + i * spacing;
            out.add(new Ring(r, Math.max(3, (int) Math.round(tntPerBlock * r))));
        }
        return out;
    }

    public static long tntPerLayer(List<Ring> rings) {
        long n = 0;
        for (Ring r : rings) n += r.count();
        return n;
    }

    /** Layers at y = startY - k*spacing for every k with y >= minY. */
    public static int layerCount(double startY, int minY, int spacing) {
        if (startY < minY) return 0;
        return (int) Math.floor((startY - minY) / spacing) + 1;
    }

    /**
     * Streams every TNT position of the whole formation, top layer first, so the work can be sliced across ticks
     * with an exact budget. Rings are aligned to the activator's yaw (first TNT of each ring straight ahead).
     */
    public static final class Sequence {
        private final List<Ring> rings;
        private final int layers;
        private final double startY, cx, cz, yawRad;
        private final int spacing;
        private int layer, ring, index;
        private final double[] out = new double[3];

        public Sequence(List<Ring> rings, int layers, double startY, int spacing, double cx, double cz, double yawDeg) {
            this.rings = rings; this.layers = layers; this.startY = startY; this.spacing = spacing;
            this.cx = cx; this.cz = cz; this.yawRad = Math.toRadians(yawDeg);
        }

        public boolean hasNext() { return layer < layers; }

        /** Returns a reused array {x, y, z}; copy values before calling next() again. */
        public double[] next() {
            Ring r = rings.get(ring);
            double a = yawRad + 2.0 * Math.PI * index / r.count();
            out[0] = cx - Math.sin(a) * r.radius();   // Minecraft: yaw 0 = +Z, yaw 90 = -X
            out[1] = startY - (double) layer * spacing;
            out[2] = cz + Math.cos(a) * r.radius();
            if (++index >= r.count()) {
                index = 0;
                if (++ring >= rings.size()) { ring = 0; layer++; }
            }
            return out;
        }

        public long remaining(long perLayer) {
            if (!hasNext()) return 0;
            long done = 0;
            for (int i = 0; i < ring; i++) done += rings.get(i).count();
            done += index;
            return (long) (layers - layer) * perLayer - done;
        }
    }
}
