package dev.smparsenal.config;

import org.bukkit.configuration.file.FileConfiguration;

/** Snapshot of config.yml with every value clamped to a sane range (a typo can never freeze the server). */
public final class ArsenalConfig {
    // cooldowns (seconds)
    public int cdNuke, cdSeek, cdYearn, cdCall, cdMace;

    // nuke
    public double nukeInnerSafetyRadius, nukeBaseOuterRadius, nukeTntPerBlock;
    public int nukeBaseRings, nukeExtraRings, nukeStartHeight, nukeVerticalSpacing, nukeMaxDepthBelow, nukeMaxTntPerTick;

    // orbital
    public int orbitalColumns, orbitalIntervalTicks, orbitalVerticalSpacing;
    public double orbitalRadius, orbitalSafetyRadius;

    // bosses
    public boolean witherEnabled, dragonEnabled, dragonAiEnabled;
    public int maxActiveDragons, dragonStuckSeconds, dragonIdleDespawnSeconds;
    public double yearnMaxTargetDistance;

    // limits
    public double tntMinecartMaxDamage;
    public boolean enforceMaceEnchantLimits, enforceStackLimits, blockStrengthPotions, sanitizeOnJoin;
    public int windBurstMax, densityMax, breachMax, enderPearlStack, windChargeStack, breezeRodStack, sanitizeIntervalTicks;

    // crafting
    public boolean enforceOnePerWorld, blockCrafterBlock;

    public static ArsenalConfig load(FileConfiguration c) {
        ArsenalConfig a = new ArsenalConfig();

        a.cdNuke = c.getInt("cooldownSeconds.nuke", 180);
        a.cdSeek = c.getInt("cooldownSeconds.seek", 180);
        a.cdYearn = c.getInt("cooldownSeconds.yearn", 300);
        a.cdCall = c.getInt("cooldownSeconds.call", 300);
        a.cdMace = c.getInt("cooldownSeconds.mace", 30);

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

        a.witherEnabled = c.getBoolean("bosses.witherEnabled", true);
        a.dragonEnabled = c.getBoolean("bosses.dragonEnabled", true);
        a.dragonAiEnabled = c.getBoolean("bosses.dragonAiEnabled", true);
        a.maxActiveDragons = (int) clamp(c.getInt("bosses.maxActiveDragons", 2), 1, 20);
        a.dragonStuckSeconds = c.getInt("bosses.dragonStuckSeconds", 30);
        a.dragonIdleDespawnSeconds = c.getInt("bosses.dragonIdleDespawnSeconds", 600);
        a.yearnMaxTargetDistance = clamp(c.getDouble("bosses.yearnMaxTargetDistance", 100.0), 8, 256);

        a.tntMinecartMaxDamage = clamp(c.getDouble("limits.tntMinecartMaxDamage", 4.0), 0, 1000);
        a.enforceMaceEnchantLimits = c.getBoolean("limits.enforceMaceEnchantLimits", true);
        a.windBurstMax = (int) clamp(c.getInt("limits.windBurstMax", 1), 1, 3);
        a.densityMax = (int) clamp(c.getInt("limits.densityMax", 3), 1, 5);
        a.breachMax = (int) clamp(c.getInt("limits.breachMax", 3), 1, 4);
        a.enforceStackLimits = c.getBoolean("limits.enforceStackLimits", true);
        a.enderPearlStack = (int) clamp(c.getInt("limits.enderPearlStack", 16), 1, 64);
        a.windChargeStack = (int) clamp(c.getInt("limits.windChargeStack", 64), 1, 64);
        a.breezeRodStack = (int) clamp(c.getInt("limits.breezeRodStack", 32), 1, 64);
        a.blockStrengthPotions = c.getBoolean("limits.blockStrengthPotions", true);
        a.sanitizeOnJoin = c.getBoolean("limits.sanitizeOnJoin", true);
        a.sanitizeIntervalTicks = (int) clamp(c.getInt("limits.sanitizeIntervalTicks", 40), 0, 1200);

        a.enforceOnePerWorld = c.getBoolean("crafting.enforceOnePerWorld", true);
        a.blockCrafterBlock = c.getBoolean("crafting.blockCrafterBlock", true);
        return a;
    }

    public int cooldownTicks(String key) {
        int s = switch (key) {
            case "nuke" -> cdNuke;
            case "seek" -> cdSeek;
            case "yearn" -> cdYearn;
            case "call" -> cdCall;
            case "mace" -> cdMace;
            default -> 0;
        };
        return Math.max(0, s) * 20;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
