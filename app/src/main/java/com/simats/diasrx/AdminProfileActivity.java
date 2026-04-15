package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityAdminProfileBinding;
import com.simats.diasrx.network.SessionManager;

public class AdminProfileActivity extends AppCompatActivity {

    private ActivityAdminProfileBinding binding;
    private SessionManager sessionManager;
    private boolean isSyncing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
 
        // Load initial data
        loadProfileInfo();

        binding.btnBack.setOnClickListener(v -> finish());

        // Personal Information
        binding.btnPersonalInfo.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        // Open Edit Profile on Avatar click
        binding.ivProfileAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        // Notifications
        binding.btnNotificationManager.setOnClickListener(v -> {
            Intent intent = new Intent(this, NotificationMasterActivity.class);
            startActivity(intent);
        });

        // Security
        binding.btnChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        // Two-Factor Auth 
        binding.switch2FA.setChecked(sessionManager.is2FAEnabled());
        binding.tv2FAStatus.setText(sessionManager.is2FAEnabled() ? "Enabled" : "Disabled");
        updateSwitchColor(sessionManager.is2FAEnabled());

        binding.switch2FA.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isSyncing) return;
            sessionManager.set2FAEnabled(isChecked);
            binding.tv2FAStatus.setText(isChecked ? "Enabled" : "Disabled");
            updateSwitchColor(isChecked);
            sync2FAToBackend(isChecked);
        });
        
        fetchSettingsFromBackend();
        // App Versions
        binding.btnAppVersion.setOnClickListener(v -> 
            Toast.makeText(this, "Checking for updates...", Toast.LENGTH_SHORT).show()
        );

        // Logout
        binding.btnLogout.setOnClickListener(v -> {
            com.simats.diasrx.utils.DialogHelper.showLogoutDialog(this, () -> {
                Toast.makeText(this, "Logging out...", Toast.LENGTH_SHORT).show();
                sessionManager.logout();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileInfo();
        fetchSettingsFromBackend();
    }

    private void loadProfileInfo() {
        binding.tvTitle.setText(sessionManager.getName());
        binding.tvSubtitle.setText(sessionManager.getEmail());

        String avatar = sessionManager.getAvatar();
        // Load Avatar using centralized utility
        com.simats.diasrx.utils.ImageUtils.loadAvatar(this, binding.ivProfileAvatar, avatar);
    }


    private void fetchSettingsFromBackend() {
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);
        apiInterface.getUserSettings().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject data = response.body();
                    
                    // 1. Update Profile Info
                    if (data.has("user")) {
                        com.google.gson.JsonObject user = data.getAsJsonObject("user");
                        String name = user.get("name").getAsString();
                        String email = user.get("email").getAsString();
                        String avatar = user.has("avatar_url") && !user.get("avatar_url").isJsonNull() ? user.get("avatar_url").getAsString() : "";
                        String phone = user.has("phone") && !user.get("phone").isJsonNull() ? user.get("phone").getAsString() : "";
                        
                        sessionManager.updateProfile(name, phone, "", "", avatar);
                        loadProfileInfo();
                    }

                    // 2. Update Settings
                    com.google.gson.JsonObject settings = data.getAsJsonObject("settings");
                    if (settings != null && settings.has("isTwoFactorEnabled")) {
                        isSyncing = true;
                        boolean isEnabled = settings.get("isTwoFactorEnabled").getAsInt() == 1;
                        sessionManager.set2FAEnabled(isEnabled);
                        binding.switch2FA.setChecked(isEnabled);
                        binding.tv2FAStatus.setText(isEnabled ? "Enabled" : "Disabled");
                        updateSwitchColor(isEnabled);
                        isSyncing = false;
                    }
                }
            }

            @Override public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });
    }

    private void sync2FAToBackend(boolean isEnabled) {
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);
        com.google.gson.JsonObject settings = new com.google.gson.JsonObject();
        settings.addProperty("isTwoFactorEnabled", isEnabled);
        // Preserve other settings from session
        settings.addProperty("isNotificationsEnabled", sessionManager.isNotifDoctorPharm());
        settings.addProperty("isWhatsAppEnabled", sessionManager.isNotifWhatsApp());
        settings.addProperty("isEmailEnabled", sessionManager.isNotifEmail());
        settings.addProperty("isSecurityAlertsEnabled", sessionManager.isNotifSecurity());
        settings.addProperty("isLatencyEnabled", sessionManager.isNotifDbLatency());
        settings.addProperty("isOnboardingEnabled", sessionManager.isNotifStaffOnboarding());

        apiInterface.updateUserSettings(settings).enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(AdminProfileActivity.this, "2FA Preference Saved", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });
    }

    private void updateSwitchColor(boolean isChecked) {
        int teal = getResources().getColor(R.color.colorTeal, null);
        int gray = android.graphics.Color.LTGRAY;
        binding.switch2FA.setTrackTintList(android.content.res.ColorStateList.valueOf(isChecked ? teal : gray));
        binding.switch2FA.setThumbTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE));
    }
}
