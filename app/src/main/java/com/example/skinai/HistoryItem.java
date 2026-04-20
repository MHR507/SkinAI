package com.example.skinai;

public class HistoryItem {
    public String userId;
    public String result;
    public int confidence;
    public String info;
    public String imageUrl;
    public long timestamp;

    public HistoryItem() {}

    public HistoryItem(String userId, String result, int confidence,
                       String info, String imageUrl, long timestamp) {
        this.userId = userId;
        this.result = result;
        this.confidence = confidence;
        this.info = info;
        this.imageUrl = imageUrl;
        this.timestamp = timestamp;
    }
}