package com.example.musicplayerapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class MyService extends Service {
    public static MediaPlayer player;
    private static final String CHANNEL_ID = "ServiceChannel";
    private Handler handler = new Handler();
    private Runnable progressRunnable;

    @Override
    public void onCreate() {
        super.onCreate();
        player = MediaPlayer.create(this, R.raw.iphone2);
        player.setLooping(false);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : "";

        if ("STOP".equals(action)) {
            stopMusic();
            sendStatusBroadcast("الموسيقى متوقفة", 0, 0);
            return START_NOT_STICKY;
        }

        if ("PLAY".equals(action)) {
            createNotificationChannel();
            startMusic();
        }

        return START_STICKY;
    }

    private void startMusic() {
        if (player == null) {
            player = MediaPlayer.create(this, R.raw.iphone2);
            player.setLooping(false);
        }

        if (!player.isPlaying()) {
            player.start();
            sendStatusBroadcast("الموسيقى مشغلة", player.getCurrentPosition(), player.getDuration());
            startProgressUpdates();
            showNotification();
        }
    }

    private void startProgressUpdates() {
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (player != null) {
                    int current = player.isPlaying() ? player.getCurrentPosition() : 0;
                    int total = player.getDuration();

                    String state = player.isPlaying() ? "الموسيقى مشغلة" : "الموسيقى متوقفة";
                    sendStatusBroadcast(state, current, total);
                    showNotification();

                    handler.postDelayed(this, 1000);
                }
            }
        };
        handler.post(progressRunnable);
    }

    private void sendStatusBroadcast(String status, int current, int total) {
        Intent broadcastIntent = new Intent("MUSIC_STATUS");
        broadcastIntent.putExtra("status", status);
        broadcastIntent.putExtra("current", current);
        broadcastIntent.putExtra("total", total);
        sendBroadcast(broadcastIntent);
    }

     private void showNotification() {
        Intent stopIntent = new Intent(this, MyService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPending = PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        int current = player != null ? player.getCurrentPosition() : 0;
        int total = player != null ? player.getDuration() : 0;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.person)
                .setContentTitle("Music Player")
                .setContentText(player != null && player.isPlaying()
                        ? formatTime(current) + " / " + formatTime(total)
                        : "الموسيقى متوقفة")
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setProgress(total, current, false)
                .addAction(android.R.drawable.ic_media_pause, "إيقاف", stopPending);

        startForeground(11, builder.build());
    }

    private String formatTime(int millis) {
        int minutes = (millis / 1000) / 60;
        int seconds = (millis / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void stopMusic() {
        if (player != null) {
            if (player.isPlaying()) {
                player.stop();
            }
            player.release();
            player = null;
        }
        handler.removeCallbacks(progressRunnable);
        stopForeground(true);
        stopSelf();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Music Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopMusic();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
