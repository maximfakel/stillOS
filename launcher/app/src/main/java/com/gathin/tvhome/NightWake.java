package com.gathin.tvhome;

/**
 * The TV's own nightly timer (config.xml, night_wake_time). MediaTek's com.mediatek.tv.agent sets the hardware clock
 * to wake the TV at 05:00:01 every night for background work with the screen off. From a full power-off the same timer
 * starts the TV from scratch, screen and all: a Xiaomi MiTV-MOSR1 came on by itself at 5 in the morning that way.
 * HomeKeyService puts the TV back to sleep when the screen came on right at that time and nobody touches the remote.
 */
final class NightWake {
    /** How long the remote has to stay untouched before the TV goes back to sleep. */
    static final long WAIT_MS = 2 * 60_000L;
    /** A start this long ago is no longer the one the timer made: the service came up for another reason. */
    static final long BOOT_MS = 5 * 60_000L;

    private NightWake() {
    }

    /** Minutes after midnight for "05:00"; -1 (off) for an empty or unreadable value. */
    static int parse(String time) {
        if (time == null || !time.trim().matches("([01]?\\d|2[0-3]):[0-5]\\d")) return -1;
        String[] p = time.trim().split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    /** True when the TV came on (minuteOfDay, secondOfMinute) from 1 minute before the timer to 2 minutes after it. */
    static boolean byTimer(int timer, int minuteOfDay, int secondOfMinute) {
        if (timer < 0) return false;
        int day = 24 * 3600;
        int after = Math.floorMod(minuteOfDay * 60 + secondOfMinute - timer * 60, day);
        return after <= 120 || after >= day - 60;
    }
}
