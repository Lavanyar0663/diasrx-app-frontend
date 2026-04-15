package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.simats.diasrx.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private String selectedRole = null; // No default selection

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Setup initial UI state - No pre-selection
        resetAllCards();

        // Click Listeners for roles
        binding.cardAdmin.setOnClickListener(v -> {
            selectedRole = "Admin";
            updateRoleSelection(binding.cardAdmin, binding.tvAdminText);
        });

        binding.cardDoctor.setOnClickListener(v -> {
            selectedRole = "Doctor";
            updateRoleSelection(binding.cardDoctor, binding.tvDoctorText);
        });

        binding.cardPharmacist.setOnClickListener(v -> {
            selectedRole = "Pharmacist";
            updateRoleSelection(binding.cardPharmacist, binding.tvPharmText);
        });

        // Click Listener for Login Button
        binding.btnLogin.setOnClickListener(v -> {
            String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
            String pwd = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

            if (selectedRole == null) {
                Toast.makeText(this, "Please select your role first", Toast.LENGTH_SHORT).show();
            } else if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
            } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            } else if (pwd.isEmpty()) {
                Toast.makeText(this, "Please enter your password", Toast.LENGTH_SHORT).show();
            } else {
                performLogin(email, pwd, selectedRole);
            }
        });

        // Click Listener for Request Access
        binding.tvRequestAccess.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RequestAccessActivity.class));
        });

        // Forgot Password
        binding.tvForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
        });

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(LoginActivity.this, SplashActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            }
        });
    }

    private void performLogin(String email, String password, String role) {
        binding.btnLogin.setEnabled(false);
        binding.btnLogin.setText("Logging in...");

        com.google.gson.JsonObject credentials = new com.google.gson.JsonObject();
        credentials.addProperty("email", email);
        credentials.addProperty("password", password);
        credentials.addProperty("role", role.toLowerCase());

        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this)
                .create(com.simats.diasrx.network.ApiInterface.class);
        retrofit2.Call<com.google.gson.JsonObject> call = apiInterface.login(credentials);

        call.enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call,
                    retrofit2.Response<com.google.gson.JsonObject> response) {
                binding.btnLogin.setEnabled(true);
                binding.btnLogin.setText("Log In");

                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject data = response.body();
                    String token = "";

                    if (data.has("token") && !data.get("token").isJsonNull()) {
                        token = data.get("token").getAsString();
                    } else if (data.has("accessToken") && !data.get("accessToken").isJsonNull()) {
                        token = data.get("accessToken").getAsString();
                    }

// 🚨 IMPORTANT CHECK
                    android.util.Log.d("LOGIN_DEBUG", "TOKEN = " + token);
                    if (token.isEmpty()) if (token.isEmpty()) {
                        Toast.makeText(LoginActivity.this, "Token missing from server!", Toast.LENGTH_LONG).show();
                        binding.btnLogin.setEnabled(true);
                        binding.btnLogin.setText("Log In");
                        return;
                    }

                    if (data.has("user") && !data.get("user").isJsonNull()) {
                        com.google.gson.JsonObject user = data.getAsJsonObject("user");
                        String userId = user.has("id") && !user.get("id").isJsonNull() ? user.get("id").getAsString() : "0";
                        String role = user.has("role") && !user.get("role").isJsonNull() ? user.get("role").getAsString() : "unknown";
                        String name = user.has("name") && !user.get("name").isJsonNull() ? user.get("name").getAsString() : "User";
                        String emailVal = user.has("email") && !user.get("email").isJsonNull() ? user.get("email").getAsString() : email;
                        String phone = user.has("phone") && !user.get("phone").isJsonNull() ? user.get("phone").getAsString() : "";
                        String dept = user.has("department") && !user.get("department").isJsonNull() ? user.get("department").getAsString() : "";
                        String title = user.has("professional_title") && !user.get("professional_title").isJsonNull() ? user.get("professional_title").getAsString() : "";

                        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(LoginActivity.this);
                        sessionManager.saveSession(token, userId, emailVal, role, name, phone, title, dept);

                        // Capture settings if present
                        if (data.has("settings") && !data.get("settings").isJsonNull()) {
                            sessionManager.saveSettings(data.getAsJsonObject("settings"));
                        }

                        Toast.makeText(LoginActivity.this, "Welcome " + name, Toast.LENGTH_SHORT).show();
                        navigateBasedOnRole(role);
                    } else {
                        Toast.makeText(LoginActivity.this, "Error: User data missing", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(LoginActivity.this, "Login Failed. Invalid credentials.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {
                binding.btnLogin.setEnabled(true);
                binding.btnLogin.setText("Log In");
                Toast.makeText(LoginActivity.this, "Network Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void navigateBasedOnRole(String backendRole) {
        if ("pharmacist".equalsIgnoreCase(backendRole)) {
            startActivity(new Intent(LoginActivity.this, PharmacistMainActivity.class));
            finish();
        } else if ("doctor".equalsIgnoreCase(backendRole)) {
            startActivity(new Intent(LoginActivity.this, DoctorMainActivity.class));
            finish();
        } else if ("admin".equalsIgnoreCase(backendRole)) {
            startActivity(new Intent(LoginActivity.this, AdminDashboardActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Unknown role: " + backendRole, Toast.LENGTH_LONG).show();
        }
    }

    private void updateRoleSelection(MaterialCardView selectedCard, android.widget.TextView selectedText) {
        resetAllCards();

        // Highlight selected card
        selectedCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.colorPrimary));
        selectedCard.setStrokeWidth(0);
        selectedText.setTextColor(ContextCompat.getColor(this, R.color.white));

        // Find image view inside the clicked card to tint it white
        if (selectedCard == binding.cardAdmin) {
            binding.ivAdminIcon.setColorFilter(ContextCompat.getColor(this, R.color.white));
        } else if (selectedCard == binding.cardDoctor) {
            binding.ivDoctorIcon.setColorFilter(ContextCompat.getColor(this, R.color.white));
        } else if (selectedCard == binding.cardPharmacist) {
            binding.ivPharmIcon.setColorFilter(ContextCompat.getColor(this, R.color.white));
        }
    }

    private void resetAllCards() {
        resetCard(binding.cardAdmin, binding.tvAdminText, binding.ivAdminIcon);
        resetCard(binding.cardDoctor, binding.tvDoctorText, binding.ivDoctorIcon);
        resetCard(binding.cardPharmacist, binding.tvPharmText, binding.ivPharmIcon);
    }

    private void resetCard(MaterialCardView card, android.widget.TextView text, android.widget.ImageView icon) {
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.colorCardUnselectedBg));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.colorOutline));
        card.setStrokeWidth(2);
        text.setTextColor(ContextCompat.getColor(this, R.color.colorTextSecondary));
        icon.setColorFilter(ContextCompat.getColor(this, R.color.colorTextSecondary));
    }
}
