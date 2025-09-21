package com.example.musicplayerapp;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.musicplayerapp.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private Intent playIntent;
    private Handler handler = new Handler();

    private final BroadcastReceiver musicStatusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("MUSIC_STATUS".equals(intent.getAction())) {
                String status = intent.getStringExtra("status");
                if (status != null) {
                    binding.tvStatus.setText(status);
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

         binding.btnPlay.setOnClickListener(view -> {
            playIntent = new Intent(this, MyService.class);
            playIntent.setAction("PLAY");
            ContextCompat.startForegroundService(this, playIntent);
            binding.tvStatus.setText("قيد التشغيل");

            handler.post(updateProgress);
        });

         binding.btnStop.setOnClickListener(view -> {
            Intent stopIntent = new Intent(this, MyService.class);
            stopIntent.setAction("STOP");
            ContextCompat.startForegroundService(this, stopIntent);
            binding.tvStatus.setText("قيد الايقاف");

            handler.removeCallbacks(updateProgress);
            binding.progressBar.setProgress(0);
            binding.tvTime.setText("00:00 / 00:00");
        });
    }

    // Runnable لتحديث البروجريس بار والعداد
    private final Runnable updateProgress = new Runnable() {
        @Override
        public void run() {
            if (MyService.player != null && MyService.player.isPlaying()) {
                int current = MyService.player.getCurrentPosition();
                int total = MyService.player.getDuration();

                binding.progressBar.setMax(total);
                binding.progressBar.setProgress(current);

                 binding.tvTime.setText(formatTime(current) + " / " + formatTime(total));
            }
            handler.postDelayed(this, 1000);
        }
    };

     private String formatTime(int millis) {
        int minutes = (millis / 1000) / 60;
        int seconds = (millis / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override
    protected void onResume() {
        super.onResume();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(musicStatusReceiver, new IntentFilter("MUSIC_STATUS"), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(musicStatusReceiver, new IntentFilter("MUSIC_STATUS"));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(musicStatusReceiver);
    }
}
