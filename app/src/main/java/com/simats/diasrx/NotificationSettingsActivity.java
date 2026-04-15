package com.simats.diasrx;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityNotificationSettingsBinding;

public class NotificationSettingsActivity extends AppCompatActivity {

    private ActivityNotificationSettingsBinding binding;
    private com.simats.diasrx.network.SessionManager sessionManager;
    private com.simats.diasrx.network.ApiInterface apiInterface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new com.simats.diasrx.network.SessionManager(this);
        apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);

        // Load initial states from SessionManager
        loadCurrentSettings();

        // Role-based UI Customization
        String role = sessionManager.getRole();
        if ("PHARMACIST".equalsIgnoreCase(role)) {
            binding.tvNotif1Title.setText("New Prescription Alert");
            binding.tvNotif1Desc.setText("Get notified when a new order arrives");
            binding.tvNotif2Title.setText("Dispensing & Stock Alerts");
            binding.tvNotif2Desc.setText("Alerts for stock levels and fulfillments");
            
            // Optionally update icons to be more pharmacy-centric
            binding.iconNewPatient.setImageResource(R.drawable.ic_medication);
        }

        // Back button navigation
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        // Handle Save Changes
        binding.btnSaveChanges.setOnClickListener(v -> {
            savePreferences();
        });

        // Optionally fetch absolute truth from backend — matching Admin pattern
        fetchSettingsFromBackend();
    }

    private void loadCurrentSettings() {
        binding.switch2FA.setChecked(sessionManager.is2FAEnabled());
        binding.switchNewPatient.setChecked(sessionManager.isNotifDoctorPharm());
        binding.switchDispensed.setChecked(sessionManager.isNotifEmail());
        binding.switchUrgent.setChecked(sessionManager.isNotifSecurity());
        binding.switchAnnouncements.setChecked(sessionManager.isNotifWhatsApp());
        binding.switchUpdates.setChecked(sessionManager.isNotifStaffOnboarding());
    }

    private void fetchSettingsFromBackend() {
        apiInterface.getUserSettings().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject settings = response.body().getAsJsonObject("settings");
                    if (settings != null) {
                        sessionManager.saveSettings(settings);
                        loadCurrentSettings();
                    }
                }
            }
            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });
    }

    private void savePreferences() {
        // 1. Update local SessionManager
        sessionManager.set2FAEnabled(binding.switch2FA.isChecked());
        sessionManager.setNotifDoctorPharm(binding.switchNewPatient.isChecked());
        sessionManager.setNotifEmail(binding.switchDispensed.isChecked());
        sessionManager.setNotifSecurity(binding.switchUrgent.isChecked());
        sessionManager.setNotifWhatsApp(binding.switchAnnouncements.isChecked());
        sessionManager.setNotifStaffOnboarding(binding.switchUpdates.isChecked());

        // 2. Sync with Backend
        binding.btnSaveChanges.setEnabled(false);
        binding.btnSaveChanges.setText("Syncing with Cloud...");

        com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("isTwoFactorEnabled", binding.switch2FA.isChecked());
        body.addProperty("isNotificationsEnabled", binding.switchNewPatient.isChecked());
        body.addProperty("isEmailEnabled", binding.switchDispensed.isChecked());
        body.addProperty("isSecurityAlertsEnabled", binding.switchUrgent.isChecked());
        body.addProperty("isWhatsAppEnabled", binding.switchAnnouncements.isChecked());
        body.addProperty("isOnboardingEnabled", binding.switchUpdates.isChecked());

        apiInterface.updateUserSettings(body).enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call, retrofit2.Response<com.google.gson.JsonObject> response) {
                binding.btnSaveChanges.setEnabled(true);
                binding.btnSaveChanges.setText("Save Global Changes");

                if (response.isSuccessful()) {
                    showSuccessPopup("Preferences Synced Successfully");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> finish(), 1500);
                } else {
                    Toast.makeText(NotificationSettingsActivity.this, "Server Error: Saved locally only.", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {
                binding.btnSaveChanges.setEnabled(true);
                binding.btnSaveChanges.setText("Save Global Changes");
                Toast.makeText(NotificationSettingsActivity.this, "Network Error: Local changes saved.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void showSuccessPopup(String message) {
        try {
            android.app.Dialog dialog = new android.app.Dialog(this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setContentView(R.layout.layout_success_popup);

            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                dialog.getWindow().setDimAmount(0.1f);
                
                // Position popup at the bottom like a Snackbar
                dialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
                android.view.WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
                params.y = 100; // Offset from bottom edge
                dialog.getWindow().setAttributes(params);
            }

            TextView tv = dialog.findViewById(R.id.tvPopupMessage);
            if (tv != null) tv.setText(message);

            dialog.setCancelable(true);
            dialog.show();

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (dialog.isShowing()) dialog.dismiss();
            }, 1400);
        } catch (Exception e) {
            // Silently ignore dialog errors
        }
    }

    @Override
    public void onBackPressed() {
        finish();
    }
}
