package com.custommusic.cosmetic;

/**
 * What the player is doing, so cosmetics can react.
 *
 * @param move 0..1, how fast the player runs
 * @param air  0..1, how much the player is in the air (jumping, falling, flying)
 * @param cape settings of the own cape, or null
 */
public record Pose(float move, float air, CapeLook cape) {
    /** How to draw the cape made from the player's own picture. */
    public record CapeLook(String texture, float width, float length, float wave, float speed,
                           boolean waves, boolean scroll, boolean pulse, boolean rainbow, boolean glitch) {}
}
