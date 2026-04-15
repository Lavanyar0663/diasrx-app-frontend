package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.simats.diasrx.adapters.DoctorAdapter;
import com.simats.diasrx.databinding.ActivityManageDoctorsBinding;
import com.simats.diasrx.models.Doctor;

import java.util.ArrayList;
import java.util.List;

public class ManageDoctorsActivity extends AppCompatActivity {

    private ActivityManageDoctorsBinding binding;
    private DoctorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageDoctorsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Back button
        binding.btnBack.setOnClickListener(v -> finish());

        // Setup RecyclerView
        binding.rvDoctors.setLayoutManager(new LinearLayoutManager(this));

        // Search logic
        binding.etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) adapter.getFilter().filter(s);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // Fab click
        binding.fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(this, NewStaffActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDoctors();
    }

    private void loadDoctors() {
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient.getClient(this).create(com.simats.diasrx.network.ApiInterface.class);
        apiInterface.getDoctors().enqueue(new retrofit2.Callback<List<com.google.gson.JsonObject>>() {
            @Override
            public void onResponse(retrofit2.Call<List<com.google.gson.JsonObject>> call, retrofit2.Response<List<com.google.gson.JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Doctor> doctorList = new ArrayList<>();
                    for (com.google.gson.JsonObject json : response.body()) {
                        String id = json.has("doctor_id") && !json.get("doctor_id").isJsonNull() ? json.get("doctor_id").getAsString() : "";
                        String name = json.has("name") && !json.get("name").isJsonNull() ? json.get("name").getAsString() : "Unknown";
                        String spec = json.has("specialization") && !json.get("specialization").isJsonNull() ? json.get("specialization").getAsString() : "General";
                        String phone = json.has("phone") && !json.get("phone").isJsonNull() ? json.get("phone").getAsString() : "N/A";
                        String email = json.has("email") && !json.get("email").isJsonNull() ? json.get("email").getAsString() : "N/A";
                        String title = json.has("professional_title") && !json.get("professional_title").isJsonNull() ? json.get("professional_title").getAsString() : "Staff";
                        String experience = json.has("experience") && !json.get("experience").isJsonNull() ? json.get("experience").getAsString() : "N/A";
                        String status = json.has("status") && !json.get("status").isJsonNull() ? json.get("status").getAsString() : "ACTIVE";
                        int patientCount = json.has("patient_count") && !json.get("patient_count").isJsonNull() ? json.get("patient_count").getAsInt() : 0;
                        
                        doctorList.add(new Doctor(id, name, spec, status, title, experience, phone, email, patientCount));
                    }
                    adapter = new DoctorAdapter(ManageDoctorsActivity.this, doctorList);
                    binding.rvDoctors.setAdapter(adapter);
                } else {
                    Toast.makeText(ManageDoctorsActivity.this, "Failed to load doctors", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(retrofit2.Call<List<com.google.gson.JsonObject>> call, Throwable t) {
                Toast.makeText(ManageDoctorsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
