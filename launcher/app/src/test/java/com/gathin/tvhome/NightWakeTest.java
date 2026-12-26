package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Only a TV that came on right at the timer may be put back to sleep. */
public class NightWakeTest {
    @Test public void readsTheTime() {
        assertEquals(300, NightWake.parse("05:00"));
        assertEquals(300, NightWake.parse(" 5:00 "));
        assertEquals(0, NightWake.parse("00:00"));
        for (String off : new String[]{null, "", "off", "24:00", "5", "05:60"}) assertEquals(-1, NightWake.parse(off));
    }

    @Test public void theTimerAndNothingElse() {
        int five = NightWake.parse("05:00");
        assertTrue(NightWake.byTimer(five, 300, 1));
        assertTrue(NightWake.byTimer(five, 299, 30));
        assertTrue(NightWake.byTimer(five, 302, 0));
        assertFalse(NightWake.byTimer(five, 302, 1));
        assertFalse(NightWake.byTimer(five, 298, 59));
        assertFalse(NightWake.byTimer(five, 17 * 60, 0));
        assertFalse("off", NightWake.byTimer(-1, 0, 0));
    }

    @Test public void aTimerAtMidnightLooksAcrossTheDay() {
        assertTrue(NightWake.byTimer(0, 23 * 60 + 59, 30));
        assertFalse(NightWake.byTimer(0, 23 * 60 + 58, 0));
    }
}
