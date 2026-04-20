package com.example.skinai;

public class BlogItem {
    public String id, title, summary, articleUrl, imageUrl, category;

    public BlogItem() {}

    public BlogItem(String id, String title, String summary,
                    String articleUrl, String imageUrl, String category) {
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.articleUrl = articleUrl;
        this.imageUrl = imageUrl;
        this.category = category;
    }
}