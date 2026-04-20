package com.example.skinai;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.*;

import com.google.firebase.firestore.*;

import java.util.*;

public class BlogActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    BlogAdapter adapter;
    List<BlogItem> fullList = new ArrayList<>();
    List<BlogItem> filteredList = new ArrayList<>();

    EditText searchBar;
    LinearLayout categoryContainer;
    String selectedCategory = "All";

    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blog);

        recyclerView = findViewById(R.id.blogRecyclerView);
        searchBar = findViewById(R.id.searchBar);
        categoryContainer = findViewById(R.id.categoryContainer);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BlogAdapter(this, filteredList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();

        setupCategories();
        loadBlogs();

        searchBar.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s.toString());
            }
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategories() {
        String[] categories = {
                "All", "Actinic Keratosis", "Basal Cell Carcinoma",
                "Benign Keratosis", "Dermatofibroma", "Melanoma",
                "Nevus", "Vascular Lesion", "Skin Care"
        };

        categoryContainer.removeAllViews();

        for (String cat : categories) {
            Button btn = new Button(this);
            btn.setText(cat);
            btn.setTextSize(11);
            btn.setPadding(24, 8, 24, 8);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(8, 0, 8, 0);
            btn.setLayoutParams(params);

            if (cat.equals(selectedCategory)) {
                btn.setBackgroundResource(R.drawable.category_selected);
                btn.setTextColor(getResources().getColor(android.R.color.white));
            } else {
                btn.setBackgroundResource(R.drawable.category_unselected);
                btn.setTextColor(getResources().getColor(android.R.color.black));
            }

            btn.setOnClickListener(v -> {
                selectedCategory = cat;
                setupCategories();
                applyFilter(searchBar.getText().toString());
            });

            categoryContainer.addView(btn);
        }
    }

    private void loadBlogs() {
        db.collection("blogs")
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        fullList.clear();
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            BlogItem item = doc.toObject(BlogItem.class);
                            if (item != null) fullList.add(item);
                        }
                        applyFilter("");
                    } else {
                        loadDefaultBlogs();
                    }
                })
                .addOnFailureListener(e -> loadDefaultBlogs());
    }

    private void loadDefaultBlogs() {
        fullList.clear();
        fullList.addAll(getDefaultBlogs());
        applyFilter(searchBar.getText().toString());
    }

    private void applyFilter(String query) {
        filteredList.clear();

        String lowerQuery = query.toLowerCase();

        for (BlogItem item : fullList) {

            if (item.title == null || item.summary == null || item.category == null)
                continue;

            boolean matchesCategory = selectedCategory.equals("All")
                    || item.category.equalsIgnoreCase(selectedCategory);

            boolean matchesSearch =
                    item.title.toLowerCase().contains(lowerQuery) ||
                            item.summary.toLowerCase().contains(lowerQuery);

            if (matchesCategory && matchesSearch) {
                filteredList.add(item);
            }
        }

        adapter.notifyDataSetChanged();
    }

    private List<BlogItem> getDefaultBlogs() {
        List<BlogItem> blogs = new ArrayList<>();

        blogs.add(new BlogItem(
                "1",
                "Understanding Actinic Keratosis",
                "Actinic keratosis is a rough, scaly patch caused by sun exposure.",
                "https://www.aad.org/public/diseases/skin-cancer/actinic-keratosis",
                "https://images.unsplash.com/photo-1596462502278-27bfdc403348?w=400",
                "Actinic Keratosis"
        ));

        blogs.add(new BlogItem(
                "2",
                "Basal Cell Carcinoma: What You Need to Know",
                "Most common skin cancer, slow growing but damaging.",
                "https://www.aad.org/public/diseases/skin-cancer/types/common/bcc",
                "https://images.unsplash.com/photo-1603575448366-1536f0d3d7b1?w=400",
                "Basal Cell Carcinoma"
        ));

        blogs.add(new BlogItem(
                "3",
                "Benign Keratosis Explained",
                "Non-cancerous growths that may resemble skin cancer.",
                "https://www.aad.org/public/diseases/a-z/seborrheic-keratoses-overview",
                "https://images.unsplash.com/photo-1580281657527-47f249e5d06d?w=400",
                "Benign Keratosis"
        ));

        blogs.add(new BlogItem(
                "4",
                "Dermatofibroma Overview",
                "Harmless firm bumps commonly on legs.",
                "https://www.aad.org/public/diseases/bumps-and-growths/dermatofibromas",
                "https://images.unsplash.com/photo-1612531385446-f7b3b4c9c1d9?w=400",
                "Dermatofibroma"
        ));

        blogs.add(new BlogItem(
                "5",
                "Melanoma Warning Signs",
                "Most dangerous skin cancer — early detection is key.",
                "https://www.aad.org/public/diseases/skin-cancer/types/common/melanoma",
                "https://images.unsplash.com/photo-1611078489935-0cb964de46d6?w=400",
                "Melanoma"
        ));

        blogs.add(new BlogItem(
                "6",
                "Moles: When to Worry",
                "Watch for changes in shape, size, or color.",
                "https://www.aad.org/public/diseases/bumps-and-growths/moles",
                "https://images.unsplash.com/photo-1604881991720-f91add269bed?w=400",
                "Nevus"
        ));

        blogs.add(new BlogItem(
                "7",
                "Vascular Lesions Guide",
                "Blood vessel-related skin marks like hemangiomas.",
                "https://www.aad.org/public/diseases/a-z/hemangiomas-overview",
                "https://images.unsplash.com/photo-1629909613654-28e377c37b09?w=400",
                "Vascular Lesion"
        ));

        blogs.add(new BlogItem(
                "8",
                "Daily Skin Care Tips",
                "Use sunscreen, avoid sun, and check skin regularly.",
                "https://www.aad.org/public/everyday-care/sun-protection",
                "https://images.unsplash.com/photo-1556228578-8c89e6adf883?w=400",
                "Skin Care"
        ));

        return blogs;
    }
}