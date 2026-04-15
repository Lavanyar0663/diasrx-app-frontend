package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityPasswordUpdatedBinding;

public class PasswordUpdatedActivity extends AppCompatActivity {

    private ActivityPasswordUpdatedBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPasswordUpdatedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean fromForgotPassword = getIntent().getBooleanExtra("from_forgot_password", false);
        if (fromForgotPassword) {
            binding.btnBackToSettings.setText("Back to Login");
        }

        // Back button navigation
        binding.btnBack.setOnClickListener(v -> navigateToSettings());
        
        // "Back to Settings" wide bottom button
        binding.btnBackToSettings.setOnClickListener(v -> navigateToSettings());
    }

    private void navigateToSettings() {
        boolean fromForgotPassword = getIntent().getBooleanExtra("from_forgot_password", false);

        Intent intent;
        if (fromForgotPassword) {
            intent = new Intent(this, LoginActivity.class);
            // Clear all activities and start Login fresh
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        } else {
            // Case where user is already logged in (Change Password from Settings)
            com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(this);
            String role = sessionManager.getRole();

            if ("doctor".equalsIgnoreCase(role)) {
                intent = new Intent(this, DoctorSettingsActivity.class);
            } else if ("admin".equalsIgnoreCase(role)) {
                intent = new Intent(this, AdminProfileActivity.class);
            } else {
                // Default to Pharmacist profile
                intent = new Intent(this, PharmacistProfileActivity.class);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }

        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        navigateToSettings();
    }
}
