package com.limelight.ui;

import java.util.Random;

/**
 * Drifting embers for the screen saver: small dots that rise slowly, sway, and fade in and out, so nothing
 * stays lit in one place. Positions are fractions of the screen (0 to 1). Plain Java so it can be tested.
 */
final class PadEmbers {
    private final Random random;
    private final float[] x;
    private final float[] y;
    private final float[] rise;
    private final float[] sway;
    private final float[] phase;
    private final float[] size;
    private float clock;

    PadEmbers(int count, long seed) {
        random = new Random(seed);
        x = new float[count];
        y = new float[count];
        rise = new float[count];
        sway = new float[count];
        phase = new float[count];
        size = new float[count];
        for (int i = 0; i < count; i++) {
            respawn(i);
            y[i] = random.nextFloat();
        }
    }

    int count() {
        return x.length;
    }

    /** Moves everything for {@code dtSec} seconds (a long pause counts as a short one). */
    void step(float dtSec) {
        float dt = Math.max(0f, Math.min(dtSec, 0.1f));
        clock += dt;
        for (int i = 0; i < x.length; i++) {
            y[i] -= rise[i] * dt;
            if (y[i] < -0.05f) respawn(i);
        }
    }

    float x(int i) {
        float sideways = (float) Math.sin(clock * 0.7f + phase[i]) * sway[i];
        return Math.max(0f, Math.min(1f, x[i] + sideways));
    }

    float y(int i) {
        return Math.max(0f, Math.min(1f, y[i]));
    }

    /** 0 (dark) to 1 (brightest): dim at the bottom and top of the screen, with a slow flicker. */
    float alpha(int i) {
        float yy = Math.max(0f, Math.min(1f, y[i]));
        float edge = Math.min(1f, Math.min(yy, 1f - yy) * 4f);
        float flicker = 0.65f + 0.35f * (float) Math.sin(clock * 1.9f + phase[i] * 3f);
        return Math.max(0f, Math.min(1f, edge * flicker));
    }

    /** 0.4 to 1: how big this ember is, relative to the largest. */
    float size(int i) {
        return size[i];
    }

    private void respawn(int i) {
        x[i] = random.nextFloat();
        y[i] = 1.02f;
        rise[i] = 0.03f + random.nextFloat() * 0.06f;
        sway[i] = 0.01f + random.nextFloat() * 0.03f;
        phase[i] = random.nextFloat() * 6.2831855f;
        size[i] = 0.4f + random.nextFloat() * 0.6f;
    }
}
