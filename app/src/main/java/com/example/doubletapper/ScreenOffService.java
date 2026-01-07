package com.example.doubletapper;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

public class ScreenOffService extends AccessibilityService {

    public static final String ACTION_LOCK_SCREEN = "com.example.doubletapper.LOCK_SCREEN";
    private LockReceiver mReceiver;
    public static boolean isServiceRunning = false;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        Log.d("ScreenOffService", "Service Connected");
        isServiceRunning = true;
        
        mReceiver = new LockReceiver();
        IntentFilter filter = new IntentFilter(ACTION_LOCK_SCREEN);
        // Registering receiver with the application context/flag if needed, but here simple register is fine for local.
        // For Android 14+ we need EXPORTED/NOT_EXPORTED, but user is on 9.
        registerReceiver(mReceiver, filter);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not using events, just using the service capability
    }

    @Override
    public void onInterrupt() {
        Log.d("ScreenOffService", "Service Interrupted");
    }

    @Override
    public boolean onUnbind(Intent intent) {
        isServiceRunning = false;
        if (mReceiver != null) {
            unregisterReceiver(mReceiver);
            mReceiver = null;
        }
        return super.onUnbind(intent);
    }

    /**
     * Receiver to listen for lock requests from MainActivity or other components
     */
    private class LockReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_LOCK_SCREEN.equals(intent.getAction())) {
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
            }
        }
    }
}
