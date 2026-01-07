package com.example.doubletapper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class SensorWakeService extends Service implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor proximitySensor;
    private Sensor accelerometer;
    private PowerManager.WakeLock wakeLock;

    private static final String CHANNEL_ID = "SensorWakeChannel";
    private static final int NOTIFICATION_ID = 123;

    // Shake detection thresholds
    private float mAccelLast;
    private float mAccelCurrent;
    private float mAccel;

    public static boolean isShakeEnabled = false;
    public static boolean isWaveEnabled = false;

    @Override
    public void onCreate() {
        super.onCreate();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        // ACQUIRE_CAUSES_WAKEUP ensures the screen turns on
        // SCREEN_BRIGHT_WAKE_LOCK is deprecated but works for older androids, 
        // asking for FULL_WAKE_LOCK or PARTIAL is different. 
        // Ideally use ACQUIRE_CAUSES_WAKEUP | SCREEN_DIM_WAKE_LOCK
        wakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "DoubleTapper:WakeLock");

        mAccel = 0.00f;
        mAccelCurrent = SensorManager.GRAVITY_EARTH;
        mAccelLast = SensorManager.GRAVITY_EARTH;

        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            isShakeEnabled = intent.getBooleanExtra("ENABLE_SHAKE", false);
            isWaveEnabled = intent.getBooleanExtra("ENABLE_WAVE", false);
        }

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("DoubleTapper Wake Service")
                .setContentText("Running in background to wake screen...")
                .setSmallIcon(R.mipmap.ic_launcher)
                .build();

        startForeground(NOTIFICATION_ID, notification);

        registerSensors();
        return START_STICKY;
    }

    private void registerSensors() {
        if (isWaveEnabled && proximitySensor != null) {
            sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
        if (isShakeEnabled && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        sensorManager.unregisterListener(this);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_PROXIMITY && isWaveEnabled) {
            // value 0 usually means "near" / covered
            if (event.values[0] < proximitySensor.getMaximumRange()) {
                // Detected something near. 
                // We typically trigger on "uncover" or immediately on cover?
                // Let's wake on "near" for simplicity, or maybe check previous state.
                wakeScreen();
            }
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER && isShakeEnabled) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            mAccelLast = mAccelCurrent;
            mAccelCurrent = (float) Math.sqrt((double) (x * x + y * y + z * z));
            float delta = mAccelCurrent - mAccelLast;
            mAccel = mAccel * 0.9f + delta; // perform low-cut filter

            if (mAccel > 12) { // 12 is a sensitivity threshold, adjust if needed
                wakeScreen();
            }
        }
    }

    private void wakeScreen() {
        if (!wakeLock.isHeld()) {
            wakeLock.acquire(3000); // Wake and hold for 3 seconds
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Sensor Wake Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }
}
