package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityProfileUpdatedSuccessBinding;

public class ProfileUpdatedSuccessActivity extends AppCompatActivity {

    private ActivityProfileUpdatedSuccessBinding binding;
    private com.simats.diasrx.network.SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileUpdatedSuccessBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new com.simats.diasrx.network.SessionManager(this);

        // Both back arrow and "Back to Profile" button navigate to Settings
        binding.toolbar.setNavigationOnClickListener(v -> navigateBack());
        binding.btnBackToProfile.setOnClickListener(v -> navigateBack());
    }

    private void navigateBack() {
        Intent intent;
        String role = sessionManager.getRole();
        if ("admin".equalsIgnoreCase(role)) {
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
