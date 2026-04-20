package com.example.skinai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    Button scanNowBtn;
    TextView lastDetection, totalScans;

    SharedPreferences prefs;
    int scanCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        scanNowBtn = findViewById(R.id.scanNowBtn);
        lastDetection = findViewById(R.id.lastDetection);
        totalScans = findViewById(R.id.totalScans);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);

        // ✅ Load saved scan count
        prefs = getSharedPreferences("SkinAI_History", MODE_PRIVATE);
        scanCount = prefs.getInt("scan_count", 0);
        String lastScan = prefs.getString("last_scan_time", "Never");

        totalScans.setText("Total Scans: " + scanCount);
        lastDetection.setText("Last detection: " + lastScan);

        scanNowBtn.setOnClickListener(v -> {

            // ✅ Increment and save
            scanCount++;
            String timeNow = android.text.format.DateFormat
                    .getTimeFormat(this).format(new java.util.Date());

            prefs.edit()
                    .putInt("scan_count", scanCount)
                    .putString("last_scan_time", timeNow)
                    .apply();

            totalScans.setText("Total Scans: " + scanCount);
            lastDetection.setText("Last detection: " + timeNow);

            Toast.makeText(this, "Opening Scanner...", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(MainActivity.this, ScanActivity.class);
            startActivity(intent);
        });

        bottomNav.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_history) {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
                return true;
            } else if (id == R.id.nav_blog) {
                Intent intent = new Intent(MainActivity.this, BlogActivity.class);
                startActivity(intent);
                return true;
            } else if (id == R.id.nav_profile) {
                Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }
}