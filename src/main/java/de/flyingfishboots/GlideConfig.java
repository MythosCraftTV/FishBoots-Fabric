package de.flyingfishboots;

/** All tuning values. Speeds are in blocks per tick (20 ticks = 1 second). */
public final class GlideConfig {
    /** Added to water_movement_efficiency (0.0 to 1.0, Depth Strider III is 1.0). */
    public static final double SWIM_BONUS = 0.25;

    /** Minimum time in water before a launch, prevents triggering on splashes. */
    public static final int MIN_WATER_TICKS = 5;
    /** Upward and forward speed when jumping out of water. */
    public static final double LAUNCH_UP = 0.60;
    public static final double LAUNCH_FORWARD = 0.45;

    /** Maximum fall speed and forward speed while gliding. */
    public static final double GLIDE_FALL_SPEED = -0.10;
    public static final double GLIDE_FORWARD = 0.38;
    /** 70 ticks = 3.5 seconds. */
    public static final int MAX_GLIDE_TICKS = 70;
    /** Pause after a glide ends in water before the next launch. */
    public static final int COOLDOWN_TICKS = 20;

    private GlideConfig() {
    }
}
