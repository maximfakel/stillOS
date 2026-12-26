package com.gathin.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import java.time.LocalTime;
import java.util.Collections;
import java.util.Map;

/**
 * Sends the remote's Home button to this launcher on remotes that emit KEYCODE_ALL_APPS for Home
 * (Xiaomi sticks and boxes). Android TV 9 routes that key only to the system-image launcher, so once
 * the stock launcher is disabled the button does nothing. Every other key passes through untouched.
 * It also puts the TV back to sleep when its nightly timer turned the screen on (NightWake).
 *
 * Enable over adb:
 *   settings put secure enabled_accessibility_services com.gathin.tvhome/.HomeKeyService
 *   settings put secure accessibility_enabled 1
 */
public class HomeKeyService extends AccessibilityService {

    /** Remote buttons that should open Settings (config.xml, settings_key_scancodes and settings_key_keycodes). */
    private int[] settingsScancodes = new int[0];
    private int[] settingsKeycodes = new int[0];
    private boolean settingsPanel;
    /** app_keys, the same map InputKeyService reads, for setups that run only this service. */
    private Map<Integer, String> appKeys = Collections.emptyMap();
    private Map<Integer, String> appScancodes = Collections.emptyMap();

    /** The TV's nightly timer in minutes after midnight, -1 for off (config.xml, night_wake_time; NightWake). */
    private int nightWake = -1;
    private boolean screenRegistered;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final BroadcastReceiver screenOn = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            cameOn(LocalTime.now());
        }
    };
    private final Runnable backToSleep = () -> {
        PowerManager power = getSystemService(PowerManager.class);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || power == null || !power.isInteractive()) return;
        Log.i("TvHome.NightWake", "came on by itself, back to sleep: " + performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN));
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        nightWake = NightWake.parse(getString(R.string.night_wake_time));
        if (nightWake >= 0) {
            if (!screenRegistered) registerReceiver(screenOn, new IntentFilter(Intent.ACTION_SCREEN_ON));
            screenRegistered = true;
            // Started from a full power-off: the screen was on before this service could hear about it.
            long up = SystemClock.elapsedRealtime();
            if (up < NightWake.BOOT_MS) cameOn(LocalTime.now().minusNanos(up * 1_000_000L));
        }
        settingsScancodes = getResources().getIntArray(R.array.settings_key_scancodes);
        // Keycodes and the panel choice can also come from a theme; theme.sh restarts this service.
        Config config = Config.load(this);
        settingsKeycodes = config.settingsKeycodes;
        settingsPanel = config.settingsKeyPanel;
        appKeys = RemoteKeys.parseAppKeys(config.appKeys);
        appScancodes = RemoteKeys.parseAppScancodes(config.appKeys);
    }

    /** The screen came on at this time: when that is the nightly timer, sleep again unless a key comes first. */
    private void cameOn(LocalTime at) {
        handler.removeCallbacks(backToSleep);
        if (!NightWake.byTimer(nightWake, at.getHour() * 60 + at.getMinute(), at.getSecond())) return;
        Log.i("TvHome.NightWake", "came on at " + at + ", the nightly timer; waiting for a key");
        handler.postDelayed(backToSleep, NightWake.WAIT_MS);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(backToSleep);
        if (screenRegistered) unregisterReceiver(screenOn);
        super.onDestroy();
    }

    private boolean isSettingsKey(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_SETTINGS) return true;
        for (int code : settingsScancodes) if (event.getScanCode() == code) return true;
        for (int code : settingsKeycodes) if (event.getKeyCode() == code) return true;
        return false;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        handler.removeCallbacks(backToSleep);   // somebody is here
        // A scancode entry is more specific than any keycode, so it goes first.
        String scanApp = appScancodes.get(event.getScanCode());
        if (scanApp != null) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) RemoteKeys.launch(this, scanApp);
            return true;
        }
        // The stock launcher handled the remote's Settings button; with it disabled the button does nothing.
        if (isSettingsKey(event)) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                Intent open = settingsPanel ? new Intent(this, QuickSettingsActivity.class)
                        : new Intent(Settings.ACTION_SETTINGS);
                startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
            return true;
        }
        String app = appKeys.get(event.getKeyCode());
        if (app != null) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) RemoteKeys.launch(this, app);
            return true;
        }
        if (event.getKeyCode() != KeyEvent.KEYCODE_ALL_APPS) return false;
        if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
            Intent home = new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .setPackage(getPackageName())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(home);
        }
        return true;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
