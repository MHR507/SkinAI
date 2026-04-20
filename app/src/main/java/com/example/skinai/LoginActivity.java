package com.example.skinai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.credentials.*;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.*;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    Button actionButton, googleSignIn;
    TextView forgotPassword;
    RadioButton loginOption, signupOption;

    FirebaseAuth mAuth;
    FirebaseFirestore db;

    boolean isLoginMode = true;
    Executor executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // UI
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        actionButton = findViewById(R.id.actionButton);
        googleSignIn = findViewById(R.id.googleSignIn);
        forgotPassword = findViewById(R.id.forgotPassword);
        loginOption = findViewById(R.id.loginOption);
        signupOption = findViewById(R.id.signupOption);

        // ✅ FIX: default mode set properly
        loginOption.setChecked(true);
        signupOption.setChecked(false);
        isLoginMode = true;
        actionButton.setText("Login");

        // Toggle Login
        loginOption.setOnClickListener(v -> {
            isLoginMode = true;
            actionButton.setText("Login");
        });

        // Toggle Signup
        signupOption.setOnClickListener(v -> {
            isLoginMode = false;
            actionButton.setText("Sign Up");
        });

        // Action Button
        actionButton.setOnClickListener(v -> {
            String userEmail = email.getText().toString().trim();
            String userPass = password.getText().toString().trim();

            if (!validate(userEmail, userPass)) return;

            if (isLoginMode) loginUser(userEmail, userPass);
            else signupUser(userEmail, userPass);
        });

        // Forgot password
        forgotPassword.setOnClickListener(v -> {
            String userEmail = email.getText().toString().trim();

            if (userEmail.isEmpty()) {
                Toast.makeText(this, "Enter email first", Toast.LENGTH_SHORT).show();
                return;
            }

            mAuth.sendPasswordResetEmail(userEmail)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(this, "Reset email sent", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Log.e("AUTH", "Reset failed", e));
        });

        // Google Sign-In
        googleSignIn.setOnClickListener(v -> signInWithGoogle());
    }

    // ---------------- VALIDATION ----------------
    private boolean validate(String email, String pass) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            this.email.setError("Invalid email");
            return false;
        }
        if (pass.length() < 6) {
            this.password.setError("Min 6 characters");
            return false;
        }
        return true;
    }

    // ---------------- LOGIN ----------------
    private void loginUser(String email, String pass) {
        mAuth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener(authResult -> {
                    Toast.makeText(this, "Login Success", Toast.LENGTH_SHORT).show();
                    goToMain();
                })
                .addOnFailureListener(e -> {
                    Log.e("AUTH", "Login failed", e);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ---------------- SIGNUP ----------------
    private void signupUser(String email, String pass) {
        mAuth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(authResult -> {

                    String uid = mAuth.getCurrentUser().getUid();

                    db.collection("users")
                            .document(uid)
                            .set(new User(email))
                            .addOnFailureListener(e ->
                                    Log.e("FIRESTORE", "User save failed", e));

                    Toast.makeText(this, "Signup Success", Toast.LENGTH_SHORT).show();
                    goToMain();
                })
                .addOnFailureListener(e -> {
                    Log.e("AUTH", "Signup failed", e);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ---------------- GOOGLE SIGN-IN ----------------
    private void signInWithGoogle() {

        String clientId = getString(R.string.default_web_client_id);

        if (clientId == null || clientId.isEmpty()) {
            Toast.makeText(this, "Google Client ID missing", Toast.LENGTH_LONG).show();
            return;
        }

        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        CredentialManager credentialManager = CredentialManager.create(this);

        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                executor,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse result) {

                        Credential credential = result.getCredential();

                        if (credential instanceof CustomCredential) {

                            CustomCredential customCredential = (CustomCredential) credential;

                            if (GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                    .equals(customCredential.getType())) {

                                GoogleIdTokenCredential googleCredential =
                                        GoogleIdTokenCredential.createFrom(customCredential.getData());

                                firebaseAuthWithGoogle(googleCredential.getIdToken());
                            } else {
                                runOnUiThread(() ->
                                        Toast.makeText(LoginActivity.this,
                                                "Invalid Google credential type",
                                                Toast.LENGTH_SHORT).show());
                            }
                        }
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        Log.e("GOOGLE_AUTH", "Google sign-in failed", e);
                        runOnUiThread(() ->
                                Toast.makeText(LoginActivity.this,
                                        "Google Sign-In Failed",
                                        Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    // ---------------- FIREBASE GOOGLE AUTH ----------------
    private void firebaseAuthWithGoogle(String idToken) {

        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);

        mAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    Toast.makeText(this, "Google Login Success", Toast.LENGTH_SHORT).show();
                    goToMain();
                })
                .addOnFailureListener(e -> {
                    Log.e("AUTH", "Google Firebase auth failed", e);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ---------------- NAVIGATION ----------------
    private void goToMain() {
        SharedPreferences prefs = getSharedPreferences("USER_SESSION", MODE_PRIVATE);
        prefs.edit().putBoolean("isLoggedIn", true).apply();

        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}