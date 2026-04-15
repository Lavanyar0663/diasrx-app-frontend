package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityPharmacistProfileBinding;

public class PharmacistProfileActivity extends AppCompatActivity {

    private ActivityPharmacistProfileBinding binding;
    private com.simats.diasrx.network.SessionManager sessionManager;
    private com.simats.diasrx.network.ApiInterface apiInterface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacistProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new com.simats.diasrx.network.SessionManager(this);
        apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);

        // Load stored user data
        String name = sessionManager.getUserName();
        String email = sessionManager.getUserEmail();
        String userId = sessionManager.getUserId();
        String designation = sessionManager.getTitle();

        binding.tvUserName.setText(name != null && !name.isEmpty() ? name : "Pharmacist");
        binding.tvUserEmail.setText(email != null && !email.isEmpty() ? email : "Not available");
        binding.tvUserId.setText("ID: " + (userId != null && !userId.isEmpty() ? userId : "N/A"));
        binding.tvRole.setText(designation != null && !designation.isEmpty() ? designation.toUpperCase() : "PHARMACIST");

        // Load Avatar
        com.simats.diasrx.utils.ImageUtils.loadAvatar(this, binding.ivPharmacistAvatar, sessionManager.getAvatar());

        // Initialize 2FA Toggle State
        binding.switchTwoFactor.setChecked(sessionManager.is2FAEnabled());

        // Handle 2FA Toggle Changes
        binding.switchTwoFactor.setOnCheckedChangeListener((buttonView, isChecked) -> {
            update2FASetting(isChecked);
        });

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnPersonalInfo.setOnClickListener(v -> {
            startActivity(new Intent(this, PharmacistPersonalInformationActivity.class));
        });

        binding.ivEditAvatar.setOnClickListener(v -> {
            startActivity(new Intent(this, PharmacistPersonalInformationActivity.class));
        });

        binding.btnChangePassword.setOnClickListener(v -> {
            startActivity(new Intent(this, ChangePasswordActivity.class));
        });
                
        binding.btnNotificationSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, NotificationSettingsActivity.class));
        });
                
        binding.btnAppLanguage.setOnClickListener(v ->
                Toast.makeText(this, "Language configuration coming soon", Toast.LENGTH_SHORT).show());

        // Logout button
        binding.btnLogout.setOnClickListener(v -> {
            com.simats.diasrx.utils.DialogHelper.showLogoutDialog(this, () -> {
                sessionManager.logout();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }

    private void update2FASetting(boolean isEnabled) {
        // 1. Update Cloud (Backend)
        com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("isTwoFactorEnabled", isEnabled);

        // Keep local in sync even if network fails (optimistic update)
        sessionManager.set2FAEnabled(isEnabled);

        apiInterface.updateUserSettings(body).enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(PharmacistProfileActivity.this, "Two-Factor Auth " + (isEnabled ? "Enabled" : "Disabled"), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(PharmacistProfileActivity.this, "Sync failed, using local preference.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {
                Toast.makeText(PharmacistProfileActivity.this, "Network Error: 2FA saved locally.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data in case settings were changed
        String name = sessionManager.getUserName();
        String designation = sessionManager.getTitle();
        
        binding.tvUserName.setText(name != null && !name.isEmpty() ? name : "Pharmacist");
        binding.tvRole.setText(designation != null && !designation.isEmpty() ? designation.toUpperCase() : "PHARMACIST");
        binding.switchTwoFactor.setChecked(sessionManager.is2FAEnabled());
        
        // Refresh Avatar
        com.simats.diasrx.utils.ImageUtils.loadAvatar(this, binding.ivPharmacistAvatar, sessionManager.getAvatar());
    }
}
