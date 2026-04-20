package com.example.skinai;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;

public class HistoryActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    HistoryAdapter adapter;
    List<HistoryItem> list;

    FirebaseFirestore db;
    FirebaseAuth auth;

    Spinner filterSpinner;
    String currentFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        recyclerView = findViewById(R.id.recyclerView);
        filterSpinner = findViewById(R.id.filterSpinner);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        list = new ArrayList<>();
        adapter = new HistoryAdapter(this, list);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        setupFilter();
        loadData("All");
    }

    private void setupFilter() {
        String[] options = {"All", "High Risk"};

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, options);

        filterSpinner.setAdapter(spinnerAdapter);

        filterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                currentFilter = options[position];
                loadData(currentFilter);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadData(String filter) {
        list.clear();

        if (auth.getCurrentUser() == null) {
            // Not logged in, load local only
            loadFromSharedPreferences(filter);
            return;
        }

        db.collection("history")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .whereEqualTo("userId", auth.getCurrentUser().getUid())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    if (queryDocumentSnapshots.isEmpty()) {
                        // ✅ Firestore empty or not working, fallback to local
                        loadFromSharedPreferences(filter);
                        return;
                    }

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        HistoryItem item = doc.toObject(HistoryItem.class);
                        if (item == null) continue;

                        if (filter.equals("High Risk") && item.confidence <= 75)
                            continue;

                        list.add(item);
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    // ✅ Firestore failed (no bucket, no internet, etc), fallback to local
                    Toast.makeText(this, "Cloud unavailable, loading local data", Toast.LENGTH_SHORT).show();
                    loadFromSharedPreferences(filter);
                });
    }

    private void loadFromSharedPreferences(String filter) {
        list.clear();

        SharedPreferences prefs = getSharedPreferences("SkinAI_History", MODE_PRIVATE);
        String json = prefs.getString("history_list", "[]");

        try {
            JSONArray array = new JSONArray(json);

            if (array.length() == 0) {
                Toast.makeText(this, "No history found", Toast.LENGTH_SHORT).show();
                adapter.notifyDataSetChanged();
                return;
            }

            for (int i = array.length() - 1; i >= 0; i--) {  // newest first
                JSONObject obj = array.getJSONObject(i);

                HistoryItem item = new HistoryItem(
                        "local",
                        obj.getString("result"),
                        obj.getInt("confidence"),
                        obj.getString("info"),
                        obj.getString("imageUrl"),
                        obj.getLong("timestamp")
                );

                if (filter.equals("High Risk") && item.confidence <= 75)
                    continue;

                list.add(item);
            }

            adapter.notifyDataSetChanged();

        } catch (Exception e) {
            Toast.makeText(this, "Failed to load local data: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}