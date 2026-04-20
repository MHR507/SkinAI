package com.example.skinai;

import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

public class DetailActivity extends AppCompatActivity {

    ImageView image;
    TextView result, confidence, info;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        image = findViewById(R.id.detailImage);
        result = findViewById(R.id.detailResult);
        confidence = findViewById(R.id.detailConfidence);
        info = findViewById(R.id.detailInfo);

        result.setText(getIntent().getStringExtra("result"));
        confidence.setText("Confidence: " + getIntent().getIntExtra("confidence", 0) + "%");
        info.setText(getIntent().getStringExtra("info"));

        Glide.with(this)
                .load(getIntent().getStringExtra("image"))
                .into(image);
    }
}