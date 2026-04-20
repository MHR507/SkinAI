package com.example.skinai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.*;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

// 🔥 Firebase Imports
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.util.HashMap;
import java.util.Map;

public class ScanActivity extends AppCompatActivity {

    ImageView imagePreview;
    Button btnCapture, btnUpload, btnAnalyze, btnMoreInfo;

    TextView resultText, confidenceText, infoText;
    ProgressBar confidenceBar;
    LinearLayout resultCard;

    Bitmap capturedBitmap;
    Uri imageUri;

    Interpreter tflite;

    // 🔥 Firebase
    FirebaseFirestore db;
    FirebaseAuth auth;
    FirebaseStorage storage;
    StorageReference storageRef;

    private String[] readableNames = {
            "Actinic Keratosis",
            "Basal Cell Carcinoma",
            "Benign Keratosis",
            "Dermatofibroma",
            "Melanoma",
            "Nevus (Mole)",
            "Vascular Lesion"
    };

    private String[] diseaseInfo = {
            "A rough, scaly patch caused by sun exposure. It may become cancerous if untreated.",
            "A common type of skin cancer that grows slowly and rarely spreads.",
            "A non-cancerous skin growth like a wart or sun spot.",
            "A harmless skin nodule, usually firm and small.",
            "A dangerous type of skin cancer that can spread quickly.",
            "A common mole that is usually harmless.",
            "Skin marks caused by blood vessels."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        // UI
        imagePreview = findViewById(R.id.imagePreview);
        btnCapture = findViewById(R.id.btnCapture);
        btnUpload = findViewById(R.id.btnUpload);
        btnAnalyze = findViewById(R.id.btnAnalyze);
        btnMoreInfo = findViewById(R.id.btnMoreInfo);

        resultText = findViewById(R.id.resultText);
        confidenceText = findViewById(R.id.confidenceText);
        confidenceBar = findViewById(R.id.confidenceBar);
        resultCard = findViewById(R.id.resultCard);
        infoText = findViewById(R.id.infoText);

        resultCard.setVisibility(LinearLayout.GONE);

        // 🔥 Firebase Init
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        storageRef = storage.getReference();

        // 🔥 Load Model
        try {
            tflite = loadModelFile();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Model load failed", Toast.LENGTH_SHORT).show();
        }

        // 📸 CAMERA
        ActivityResultLauncher<Intent> cameraLauncher =
                registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                                Bundle extras = result.getData().getExtras();
                                if (extras != null) {
                                    capturedBitmap = (Bitmap) extras.get("data");
                                    if (capturedBitmap != null) {
                                        imagePreview.setImageBitmap(capturedBitmap);
                                        imageUri = null;
                                    }
                                }
                            }
                        });

        // 🖼 GALLERY
        ActivityResultLauncher<String> galleryLauncher =
                registerForActivityResult(new ActivityResultContracts.GetContent(),
                        uri -> {
                            if (uri != null) {
                                imageUri = uri;
                                capturedBitmap = null;
                                imagePreview.setImageURI(uri);
                            }
                        });

        // 📸 Capture Button
        btnCapture.setOnClickListener(v -> {
            if (!checkCameraPermission()) {
                requestCameraPermission();
                return;
            }
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(intent);
        });

        // 🖼 Upload
        btnUpload.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        // 🤖 Analyze
        btnAnalyze.setOnClickListener(v -> analyzeImage());

        // 🗺 FIND DOCTOR
        btnMoreInfo.setText("Find Doctor");
        btnMoreInfo.setOnClickListener(v -> {
            Uri uri = Uri.parse("geo:0,0?q=dermatologist near me");
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, uri);
            mapIntent.setPackage("com.google.android.apps.maps");

            try {
                startActivity(mapIntent);
            } catch (Exception e) {
                Toast.makeText(this, "Google Maps not installed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // 🔐 Permission
    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{android.Manifest.permission.CAMERA}, 101);
    }

    // 🔥 Load Model
    private Interpreter loadModelFile() throws IOException {
        FileInputStream inputStream = new FileInputStream(getAssets().openFd("ham10000.tflite").getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = getAssets().openFd("ham10000.tflite").getStartOffset();
        long declaredLength = getAssets().openFd("ham10000.tflite").getDeclaredLength();
        return new Interpreter(fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength));
    }

    // 🖼 Preprocess
    private ByteBuffer preprocessImage(Bitmap bitmap) {
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, 224, 224, true);

        ByteBuffer buffer = ByteBuffer.allocateDirect(4 * 224 * 224 * 3);
        buffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[224 * 224];
        resized.getPixels(pixels, 0, 224, 0, 0, 224, 224);

        int pixel = 0;
        for (int i = 0; i < 224; i++) {
            for (int j = 0; j < 224; j++) {
                int val = pixels[pixel++];

                buffer.putFloat(((val >> 16) & 0xFF) / 255.0f);
                buffer.putFloat(((val >> 8) & 0xFF) / 255.0f);
                buffer.putFloat((val & 0xFF) / 255.0f);
            }
        }

        buffer.rewind();
        return buffer;
    }

    // 🤖 AI LOGIC
    private void analyzeImage() {

        if (capturedBitmap == null && imageUri == null) {
            Toast.makeText(this, "Please capture or upload image first", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Bitmap bitmap;

            if (capturedBitmap != null) {
                bitmap = capturedBitmap;
            } else {
                bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
            }

            ByteBuffer input = preprocessImage(bitmap);

            float[][] output = new float[1][7];
            tflite.run(input, output);

            int maxIndex = 0;
            float maxConfidence = 0;

            for (int i = 0; i < 7; i++) {
                if (output[0][i] > maxConfidence) {
                    maxConfidence = output[0][i];
                    maxIndex = i;
                }
            }

            int confidence = (int) (maxConfidence * 100);

            SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
            int threshold = prefs.getInt("threshold", 70);

            // 🔥 KEEP YOUR ORIGINAL BEHAVIOR
            if (confidence < threshold) {
                resultText.setText("Result: Uncertain");
                confidenceText.setText("Confidence: " + confidence + "% (Threshold: " + threshold + "%)");
                confidenceBar.setProgress(confidence);

                infoText.setText(
                        "⚠️ Low confidence result.\n\n" +
                                "Try clearer image or better lighting.\n\n" +
                                "⚠️ This AI prediction is not a medical diagnosis."
                );

                resultCard.setVisibility(LinearLayout.VISIBLE);
                return;
            }

            String result = readableNames[maxIndex];
            String info = diseaseInfo[maxIndex];

            // 🔥 SAVE ONLY VALID RESULT
            Toast.makeText(this, "UPLOAD FUNCTION CALLED", Toast.LENGTH_SHORT).show();
            uploadImageAndSave(bitmap, result, confidence, info);

            String warning;
            if (result.contains("Melanoma") || result.contains("Carcinoma")) {
                warning = "⚠️ High risk detected. Consult a doctor immediately.";
            } else {
                warning = "It may be less serious, but consulting a doctor is recommended.";
            }

            resultText.setText("Result: " + result);
            confidenceText.setText("Confidence: " + confidence + "% (Threshold: " + threshold + "%)");
            confidenceBar.setProgress(confidence);

            infoText.setText(
                    "About: " + info + "\n\n" +
                            warning + "\n\n" +
                            "⚠️ This AI prediction is not a medical diagnosis."
            );

            resultCard.setVisibility(LinearLayout.VISIBLE);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error analyzing image", Toast.LENGTH_SHORT).show();
        }
    }

    // 🔥 SAVE IMAGE + RESULT
    private void uploadImageAndSave(Bitmap bitmap, String result, int confidence, String info) {

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not logged in!", Toast.LENGTH_LONG).show();
            return;
        }

        String userId = user.getUid();

        // Compress bitmap
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
        byte[] data = baos.toByteArray();

        // Build path and reference
        String path = "images/" + userId + "/" + System.currentTimeMillis() + ".jpg";

        // ✅ Always initialize fresh from getInstance() — never rely on a class-level storageRef
        StorageReference ref = FirebaseStorage.getInstance().getReference().child(path);

        ref.putBytes(data)
                .addOnSuccessListener(taskSnapshot -> {
                    // ✅ Use taskSnapshot to get download URL, more reliable than calling ref.getDownloadUrl()
                    taskSnapshot.getStorage().getDownloadUrl()
                            .addOnSuccessListener(uri -> {

                                HistoryItem item = new HistoryItem(
                                        userId,
                                        result,
                                        confidence,
                                        info,
                                        uri.toString(),
                                        System.currentTimeMillis()
                                );

                                db.collection("history")
                                        .add(item)
                                        .addOnSuccessListener(doc -> {
                                            Toast.makeText(this, "Saved to history!", Toast.LENGTH_SHORT).show();
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(this, "Firestore ERROR: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                        });

                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "URL ERROR: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                saveToSharedPreferences(bitmap, result, confidence, info);
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "UPLOAD ERROR: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    saveToSharedPreferences(bitmap, result, confidence, info);
                });
    }

    private void saveToSharedPreferences(Bitmap bitmap, String result, int confidence, String info) {
        SharedPreferences prefs = getSharedPreferences("SkinAI_History", MODE_PRIVATE);

        String existing = prefs.getString("history_list", "[]");

        try {
            // ✅ Save image to internal storage as a file
            String filename = "scan_" + System.currentTimeMillis() + ".jpg";
            FileOutputStream fos = openFileOutput(filename, MODE_PRIVATE);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();

            // ✅ Get the full file path
            String imagePath = getFilesDir().getAbsolutePath() + "/" + filename;

            JSONArray array = new JSONArray(existing);
            JSONObject entry = new JSONObject();
            entry.put("result", result);
            entry.put("confidence", confidence);
            entry.put("info", info);
            entry.put("timestamp", System.currentTimeMillis());
            entry.put("imageUrl", imagePath); // ✅ real local path now

            array.put(entry);

            prefs.edit().putString("history_list", array.toString()).apply();

            Toast.makeText(this, "Saved locally!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Local save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}