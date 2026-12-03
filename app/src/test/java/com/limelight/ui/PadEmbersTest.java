package com.limelight.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PadEmbersTest {
    @Test
    public void embersStayOnScreenAndGlowBetweenZeroAndOne() {
        PadEmbers e = new PadEmbers(28, 7);
        assertEquals(28, e.count());
        for (int frame = 0; frame < 30 * 120; frame++) {
            e.step(1 / 30f);
            for (int i = 0; i < e.count(); i++) {
                assertTrue(e.x(i) >= 0f && e.x(i) <= 1f);
                assertTrue(e.y(i) >= 0f && e.y(i) <= 1f);
                assertTrue(e.alpha(i) >= 0f && e.alpha(i) <= 1f);
                assertTrue(e.size(i) >= 0.4f && e.size(i) <= 1f);
            }
        }
    }

    @Test
    public void embersRiseAndComeBackFromTheBottom() {
        PadEmbers e = new PadEmbers(1, 3);
        float start = e.y(0);
        e.step(0.1f);
        assertTrue(e.y(0) < start);
        boolean wrapped = false;
        float last = e.y(0);
        for (int i = 0; i < 30 * 200; i++) {
            e.step(1 / 30f);
            if (e.y(0) > last + 0.5f) wrapped = true;
            last = e.y(0);
        }
        assertTrue(wrapped);
    }

    @Test
    public void embersFadeAtTheEdgesSoNothingPopsIn() {
        PadEmbers e = new PadEmbers(40, 11);
        for (int i = 0; i < e.count(); i++) {
            if (e.y(i) > 0.98f || e.y(i) < 0.02f) assertTrue(e.alpha(i) < 0.1f);
        }
    }
}
