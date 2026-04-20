package com.example.skinai;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileActivity extends AppCompatActivity {

    TextView name, email, thresholdValue;
    SeekBar seekBar;
    Button logout;
    Button saveBtn;
    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        name = findViewById(R.id.name);
        email = findViewById(R.id.email);
        seekBar = findViewById(R.id.seekBar);
        thresholdValue = findViewById(R.id.thresholdValue);
        logout = findViewById(R.id.logout);
        saveBtn = findViewById(R.id.saveBtn);

        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            email.setText(user.getEmail());
            // You can customize later
        }

        // 🔥 Load saved name (if any)
        SharedPreferences prefss = getSharedPreferences("settings", MODE_PRIVATE);
        String savedName = prefss.getString("name", "");
        if (!savedName.isEmpty()) {
            name.setText(savedName);
        } else if (user != null) {
            // Optional: use email prefix or a default
            name.setText("SkinAI User");
        }

        // 🔥 Load saved threshold
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        int savedValue = prefs.getInt("threshold", 70);

        seekBar.setProgress(savedValue);
        thresholdValue.setText(savedValue + "%");

        // 🔥 Update threshold
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                thresholdValue.setText(value + "%");

                prefs.edit().putInt("threshold", value).apply();
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // 🔥 Logout
        logout.setOnClickListener(v -> {
            auth.signOut();
            startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
            finish();
        });

        saveBtn.setOnClickListener(v -> {
            String newName = name.getText().toString().trim();

            if (newName.isEmpty()) {
                name.setError("Enter your name");
                return;
            }

            prefs.edit().putString("name", newName).apply();
            Toast.makeText(this, "Name updated!", Toast.LENGTH_SHORT).show();
        });

    }
}