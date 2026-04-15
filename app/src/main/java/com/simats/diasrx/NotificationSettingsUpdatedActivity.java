package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityNotificationSettingsUpdatedBinding;

public class NotificationSettingsUpdatedActivity extends AppCompatActivity {

    private ActivityNotificationSettingsUpdatedBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationSettingsUpdatedBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Back to Settings button
        binding.btnBackToSettings.setOnClickListener(v -> navigateBack());
    }

    private void navigateBack() {
        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(this);
        Intent intent;
        if ("admin".equalsIgnoreCase(sessionManager.getRole())) {
            intent = new Intent(this, AdminProfileActivity.class);
        } else {
            intent = new Intent(this, DoctorSettingsActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        navigateBack();
    }
}
