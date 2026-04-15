package com.simats.diasrx;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.diasrx.databinding.ActivityPharmacistPersonalInformationBinding;
import com.simats.diasrx.network.SessionManager;

public class PharmacistPersonalInformationActivity extends AppCompatActivity {

    private ActivityPharmacistPersonalInformationBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPharmacistPersonalInformationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Back button
        binding.btnBack.setOnClickListener(v -> finish());

        // Edit Profile navigation
        binding.btnEditProfile.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        loadProfileData();
    }

    private void loadProfileData() {
        SessionManager sessionManager = new SessionManager(this);
        String name = sessionManager.getName();
        String email = sessionManager.getEmail();
        String userId = sessionManager.getUserId();
        String phone = sessionManager.getPhone();
        String title = sessionManager.getTitle();
        String spec = sessionManager.getSpec();
        String avatar = sessionManager.getAvatar();

        // Update UI fields
        binding.tvProfileName.setText(name != null && !name.isEmpty() ? name : "Pharmacist");
        binding.tvFullName.setText(name != null && !name.isEmpty() ? name : "Pharmacist");
        binding.tvEmail.setText(email != null && !email.isEmpty() ? email : "Not available");
        binding.tvEmployeeId.setText(userId != null && !userId.isEmpty() ? userId : "N/A");
        
        binding.tvMobile.setText(phone != null && !phone.isEmpty() ? phone : "Not available");
        binding.tvDesignation.setText(title != null && !title.isEmpty() ? title : "Pharmacist");
        binding.tvDepartment.setText(spec != null && !spec.isEmpty() ? spec : "Pharmacy Dept.");
        binding.tvProfileRole.setText(title != null && !title.isEmpty() ? title : "Pharmacist");

        // Load Avatar
        com.simats.diasrx.utils.ImageUtils.loadAvatar(this, binding.ivAvatar, avatar);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileData();
    }
}
