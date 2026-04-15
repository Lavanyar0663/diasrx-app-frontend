package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityNotificationMasterBinding;

public class NotificationMasterActivity extends AppCompatActivity {

    private ActivityNotificationMasterBinding binding;
    private com.simats.diasrx.network.SessionManager sessionManager;
    private boolean isSyncing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationMasterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new com.simats.diasrx.network.SessionManager(this);

        // Back button
        binding.btnBack.setOnClickListener(v -> finish());

        // Save button
        binding.btnSave.setOnClickListener(v -> {
            saveSettingsToBackend();
        });

        // Initialize from session first
        setupSwitchListeners();
        
        // Then fetch from backend for absolute truth
        fetchSettingsFromBackend();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSwitchesUI();
    }

    private void fetchSettingsFromBackend() {
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);
        apiInterface.getUserSettings().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject settings = response.body().getAsJsonObject("settings");
                    if (settings != null) {
                        isSyncing = true;
                        sessionManager.setNotifDoctorPharm(settings.get("isNotificationsEnabled").getAsInt() == 1);
                        sessionManager.setNotifWhatsApp(settings.get("isWhatsAppEnabled").getAsInt() == 1);
                        sessionManager.setNotifEmail(settings.get("isEmailEnabled").getAsInt() == 1);
                        sessionManager.setNotifSecurity(settings.get("isSecurityAlertsEnabled").getAsInt() == 1);
                        sessionManager.setNotifDbLatency(settings.get("isLatencyEnabled").getAsInt() == 1);
                        sessionManager.setNotifStaffOnboarding(settings.get("isOnboardingEnabled").getAsInt() == 1);
                        
                        // Update UI
                        updateSwitchesUI();
                        isSyncing = false;
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {
                // Keep local session if network fails
            }
        });
    }

    private void updateSwitchesUI() {
        isSyncing = true;
        binding.switch1.setChecked(sessionManager.isNotifDoctorPharm());
        binding.switch2.setChecked(sessionManager.isNotifWhatsApp());
        binding.switch3.setChecked(sessionManager.isNotifEmail());
        binding.switch4.setChecked(sessionManager.isNotifSecurity());
        binding.switch5.setChecked(sessionManager.isNotifDbLatency());
        binding.switch6.setChecked(sessionManager.isNotifStaffOnboarding());
        
        updateSwitchColors();
        isSyncing = false;
    }

    private void updateSwitchColors() {
        int teal = getResources().getColor(R.color.colorTeal, null);
        int gray = android.graphics.Color.LTGRAY;
        
        binding.switch1.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch1.isChecked() ? teal : gray));
        binding.switch2.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch2.isChecked() ? teal : gray));
        binding.switch3.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch3.isChecked() ? teal : gray));
        binding.switch4.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch4.isChecked() ? teal : gray));
        binding.switch5.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch5.isChecked() ? teal : gray));
        binding.switch6.setTrackTintList(android.content.res.ColorStateList.valueOf(binding.switch6.isChecked() ? teal : gray));
    }

    private void saveSettingsToBackend() {
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);
        com.google.gson.JsonObject settings = new com.google.gson.JsonObject();
        settings.addProperty("isTwoFactorEnabled", sessionManager.is2FAEnabled());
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
                    Toast.makeText(NotificationMasterActivity.this, "Settings saved to cloud", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(NotificationMasterActivity.this, NotificationSettingsUpdatedActivity.class);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(NotificationMasterActivity.this, "Failed to sync with cloud", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {
                Toast.makeText(NotificationMasterActivity.this, "Storage error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupSwitchListeners() {
        // Initialize switch states
        isSyncing = true;
        updateSwitchesUI();
        isSyncing = false;

        // Setup real-time saving to session only
        binding.switch1.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifDoctorPharm(checked);
            updateSwitchColors();
        });
        binding.switch2.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifWhatsApp(checked);
            updateSwitchColors();
        });
        binding.switch3.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifEmail(checked);
            updateSwitchColors();
        });
        binding.switch4.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifSecurity(checked);
            updateSwitchColors();
        });
        binding.switch5.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifDbLatency(checked);
            updateSwitchColors();
        });
        binding.switch6.setOnCheckedChangeListener((v, checked) -> {
            if (isSyncing) return;
            sessionManager.setNotifStaffOnboarding(checked);
            updateSwitchColors();
        });
    }
}
