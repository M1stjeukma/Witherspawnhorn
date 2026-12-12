package dev.smparsenal.config;

import org.bukkit.configuration.file.FileConfiguration;

/** Snapshot of config.yml (values clamped so a typo cannot freeze the server). */
public final class ArsenalConfig {
    // nuke
    public double nukeInnerSafetyRadius, nukeBaseOuterRadius, nukeTntPerBlock;
    public int nukeBaseRings, nukeExtraRings, nukeStartHeight, nukeVerticalSpacing, nukeMaxDepthBelow, nukeMaxTntPerTick;

    // orbital
    public int orbitalColumns, orbitalIntervalTicks, orbitalVerticalSpacing;
    public double orbitalRadius, orbitalSafetyRadius;

    // seek (wither horn)
    public int seekPerSide, seekSpawnTicks;
    public boolean seekAbove;
    public double seekSideSpacing, seekAboveHeight;

    public static ArsenalConfig load(FileConfiguration c) {
        ArsenalConfig a = new ArsenalConfig();

        a.nukeInnerSafetyRadius = clamp(c.getDouble("nuke.innerSafetyRadius", 10.0), 0, 64);
        a.nukeBaseOuterRadius = Math.max(a.nukeInnerSafetyRadius + 1, clamp(c.getDouble("nuke.baseOuterRadius", 20.0), 1, 128));
        a.nukeBaseRings = (int) clamp(c.getInt("nuke.baseRings", 18), 2, 200);
        a.nukeExtraRings = (int) clamp(c.getInt("nuke.extraRings", 10), 0, 200);
        a.nukeTntPerBlock = clamp(c.getDouble("nuke.tntPerBlockOfRadius", 4.0), 0.5, 16);
        a.nukeStartHeight = (int) clamp(c.getInt("nuke.startHeightAboveActivation", 20), 0, 400);
        a.nukeVerticalSpacing = (int) clamp(c.getInt("nuke.verticalSpacing", 7), 1, 64);
        a.nukeMaxDepthBelow = (int) clamp(c.getInt("nuke.maxDepthBelowPlayer", 60), 0, 2000);
        a.nukeMaxTntPerTick = (int) clamp(c.getInt("nuke.maxTntPerTick", 600), 1, 20000);

        a.orbitalColumns = (int) clamp(c.getInt("orbital.columns", 25), 1, 500);
        a.orbitalIntervalTicks = (int) clamp(c.getInt("orbital.intervalTicks", 2), 1, 200);
        a.orbitalSafetyRadius = clamp(c.getDouble("orbital.safetyRadius", 5.0), 0, 64);
        a.orbitalRadius = Math.max(a.orbitalSafetyRadius + 3, clamp(c.getDouble("orbital.radius", 40.0), 4, 128));
        a.orbitalVerticalSpacing = (int) clamp(c.getInt("orbital.verticalSpacing", 7), 1, 64);

        a.seekPerSide = (int) clamp(c.getInt("seek.withersPerSide", 1), 0, 10);
        a.seekSideSpacing = clamp(c.getDouble("seek.sideSpacing", 4.0), 2, 20);
        a.seekAbove = c.getBoolean("seek.witherAbove", true);
        a.seekAboveHeight = clamp(c.getDouble("seek.aboveHeight", 6.0), 2, 30);
        a.seekSpawnTicks = (int) clamp(c.getInt("seek.spawnAnimationTicks", 220), 0, 1200);
        return a;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
