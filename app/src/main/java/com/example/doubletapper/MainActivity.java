package com.example.doubletapper;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button btnEnable;
    private Button btnLock;
    private Switch switchShake;
    private Switch switchWave;

    private static final String PREFS_NAME = "DoubleTapperPrefs";
    private static final String KEY_SHAKE = "shake_enabled";
    private static final String KEY_WAVE = "wave_enabled";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        btnEnable = findViewById(R.id.btnEnableService);
        btnLock = findViewById(R.id.btnLock);
        switchShake = findViewById(R.id.switchShake);
        switchWave = findViewById(R.id.switchWave);

        // Load Prefs
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isShake = prefs.getBoolean(KEY_SHAKE, false);
        boolean isWave = prefs.getBoolean(KEY_WAVE, false);
        switchShake.setChecked(isShake);
        switchWave.setChecked(isWave);

        updateServiceState(isShake, isWave);

        switchShake.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_SHAKE, isChecked).apply();
            updateServiceState(isChecked, switchWave.isChecked());
        });

        switchWave.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_WAVE, isChecked).apply();
            updateServiceState(switchShake.isChecked(), isChecked);
        });

        btnEnable.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                startActivity(intent);
            }
        });

        btnLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isServiceEnabled()) {
                    Intent lockIntent = new Intent(ScreenOffService.ACTION_LOCK_SCREEN);
                    sendBroadcast(lockIntent);
                } else {
                    Toast.makeText(MainActivity.this, "Please enable the service first", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateServiceState(boolean isShake, boolean isWave) {
        Intent serviceIntent = new Intent(this, SensorWakeService.class);
        if (isShake || isWave) {
            serviceIntent.putExtra("ENABLE_SHAKE", isShake);
            serviceIntent.putExtra("ENABLE_WAVE", isWave);
            // On Android 8+ (Oreo), we must use startForegroundService, but standard startService is also fine 
            // if the service immediately calls startForeground, which ours does.
            // Android 9 is SDK 28.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        } else {
            stopService(serviceIntent);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        boolean enabled = isServiceEnabled();
        if (enabled) {
            statusText.setText("Service Status: ENABLED");
            statusText.setTextColor(0xFF4CAF50); // Green
            btnEnable.setEnabled(false);
            btnEnable.setText("Service is Running");
        } else {
            statusText.setText("Service Status: DISABLED");
            statusText.setTextColor(0xFFF44336); // Red
            btnEnable.setEnabled(true);
            btnEnable.setText(R.string.enable_service);
        }
    }

    private boolean isServiceEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        List<AccessibilityServiceInfo> enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        for (AccessibilityServiceInfo service : enabledServices) {
            if (service.getId().contains(getPackageName())) {
                return true;
            }
        }
        return false;
    }
}
