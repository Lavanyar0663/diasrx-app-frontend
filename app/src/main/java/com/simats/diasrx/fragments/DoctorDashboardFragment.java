/**
 * Unified Doctor Dashboard Fragment
 * Updated to handle dynamic doctor_id for prescription fetching.
 */
package com.simats.diasrx.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.simats.diasrx.databinding.FragmentDoctorDashboardBinding;

public class DoctorDashboardFragment extends Fragment {

    private FragmentDoctorDashboardBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                    @Nullable Bundle savedInstanceState) {
        binding = FragmentDoctorDashboardBinding.inflate(inflater, container, false);

        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(requireContext());
        String doctorName = sessionManager.getName();
        if (doctorName != null && !doctorName.isEmpty()) {
            String cleanName = doctorName;
            if (cleanName.toLowerCase().startsWith("dr. ")) {
                cleanName = cleanName.substring(4).trim();
            } else if (cleanName.toLowerCase().startsWith("dr.")) {
                cleanName = cleanName.substring(3).trim();
            } else if (cleanName.toLowerCase().startsWith("dr ")) {
                cleanName = cleanName.substring(3).trim();
            }
            binding.tvDoctorName.setText("Dr. " + cleanName);
        }
 
        updateGreeting();
        setupRecentActivity();
        setupClickListeners();
        fetchDoctorProfile();
        refreshProfileUI();
 
        return binding.getRoot();
    }

    private void updateGreeting() {
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String greeting = "Good Morning,";
        if (hour >= 12 && hour < 17) greeting = "Good Afternoon,";
        else if (hour >= 17 || hour < 4) greeting = "Good Evening,";
        binding.tvGreeting.setText(greeting);
    }

    private void fetchDoctorProfile() {
        if (getContext() == null || binding == null) return;
        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient
                .getClient(getContext()).create(com.simats.diasrx.network.ApiInterface.class);
        
        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(requireContext());

        apiInterface.getDoctorProfile().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call,
                                   retrofit2.Response<com.google.gson.JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject p = response.body();
                    String dept = p.has("specialty") ? p.get("specialty").getAsString() : "General Medicine";
                    
                    if (binding.tvDeptLoad != null) binding.tvDeptLoad.setText(dept + " OPD Load");
                    if (binding.tvDeptName != null) binding.tvDeptName.setText("Dept: " + dept);

                    // SAVE DOCTOR ID FOR FUTURE CALLS
                    if (p.has("id")) {
                        sessionManager.setDoctorId(p.get("id").getAsString());
                        refreshDashboardData(); // Call unified data fetcher
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshDashboardData();
        refreshProfileUI();
    }

    private void refreshProfileUI() {
        if (getContext() == null || binding == null) return;
        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(requireContext());
        com.simats.diasrx.utils.ImageUtils.loadAvatar(requireContext(), binding.ivDoctorAvatar, sessionManager.getAvatar());
    }

    private void setupRecentActivity() {
        binding.rvRecentActivity.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(getContext()));
    }

    private void refreshDashboardData() {
        if (getContext() == null || binding == null) return;

        com.simats.diasrx.network.ApiInterface apiInterface = com.simats.diasrx.network.ApiClient
                .getClient(getContext()).create(com.simats.diasrx.network.ApiInterface.class);

        // 1. Fetch Dashboard Info (Name, Dept, OPD Load)
        apiInterface.getDoctorDashboardInfo().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call,
                                   retrofit2.Response<com.google.gson.JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject info = response.body();
                    
                    // Update Doctor Name
                    String name = info.has("doctorName") ? info.get("doctorName").getAsString() : "";
                    if (!name.isEmpty()) {
                        binding.tvDoctorName.setText("Dr. " + name);
                    }

                    // Update Dept Info
                    String dept = info.has("department") ? info.get("department").getAsString() : "General Medicine";
                    if (binding.tvDeptLoad != null) binding.tvDeptLoad.setText(dept + " OPD Load");
                    if (binding.tvDeptName != null) binding.tvDeptName.setText("Dept: " + dept);

                    // Update OPD Load Today
                    int opdToday = info.has("opdLoad") ? info.get("opdLoad").getAsInt() : 0;
                    if (binding.tvOpdToday != null) {
                        binding.tvOpdToday.setText("OPD: " + opdToday + " today");
                    }

                    // Progress bar logic (Capacity = 20 for 100%)
                    int loadPercent = Math.min(100, (opdToday * 5)); 
                    if (binding.tvDeptLoadValue != null) {
                        binding.tvDeptLoadValue.setText(loadPercent + "%");
                        binding.tvDeptLoadValue.setVisibility(View.VISIBLE);
                    }
                    if (binding.pbDeptLoad != null) {
                        binding.pbDeptLoad.setProgress(loadPercent);
                        binding.pbDeptLoad.setVisibility(View.VISIBLE);
                    }
                }
            }
            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });

        // 2. Fetch Doctor Stats (Patients, Pending, Dispensed Counts)
        apiInterface.getDoctorStats().enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<com.google.gson.JsonObject> call,
                                   retrofit2.Response<com.google.gson.JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    com.google.gson.JsonObject stats = response.body();
                    
                    int totalPatients = stats.has("totalPatients") ? stats.get("totalPatients").getAsInt() : 0;
                    int pendingCount = stats.has("pendingPrescriptions") ? stats.get("pendingPrescriptions").getAsInt() : 0;
                    int dispensedCount = stats.has("dispensedPrescriptions") ? stats.get("dispensedPrescriptions").getAsInt() : 0;

                    if (binding.tvPatientsBadge != null) binding.tvPatientsBadge.setText(totalPatients + " Patients");
                    if (binding.tvPendingCount != null) binding.tvPendingCount.setText(String.valueOf(pendingCount));
                    if (binding.tvDispensedCount != null) binding.tvDispensedCount.setText(String.valueOf(dispensedCount));
                }
            }
            @Override
            public void onFailure(retrofit2.Call<com.google.gson.JsonObject> call, Throwable t) {}
        });

        // 3. Fetch Prescriptions for Recent Activity
        com.simats.diasrx.network.SessionManager sessionManager = new com.simats.diasrx.network.SessionManager(requireContext());
        String doctorId = sessionManager.getDoctorId();
        if (doctorId == null || doctorId.isEmpty()) doctorId = sessionManager.getUserId();
        if (doctorId == null || doctorId.isEmpty()) return;

        apiInterface.getPrescriptionsByDoctor(doctorId).enqueue(new retrofit2.Callback<java.util.List<com.google.gson.JsonObject>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call,
                                   retrofit2.Response<java.util.List<com.google.gson.JsonObject>> response) {
                if (getActivity() == null || binding == null) return;
                if (response.isSuccessful() && response.body() != null) {
                    java.util.List<com.google.gson.JsonObject> fullList = response.body();
                    java.util.LinkedHashMap<String, com.google.gson.JsonObject> patientMap = new java.util.LinkedHashMap<>();

                    for (com.google.gson.JsonObject presc : fullList) {
                        String pid = presc.has("patient_name") && !presc.get("patient_name").isJsonNull() ? presc.get("patient_name").getAsString().trim().toLowerCase() : "unknown";
                        if (!patientMap.containsKey(pid)) {
                            patientMap.put(pid, presc);
                        }
                        if (patientMap.size() >= 3) break;
                    }

                    java.util.List<com.simats.diasrx.models.DashboardActivityItem> items = new java.util.ArrayList<>();
                    for (com.google.gson.JsonObject presc : patientMap.values()) {
                        String patientName = presc.has("patient_name") ? presc.get("patient_name").getAsString() : "Patient";
                        String createdAt = presc.has("created_at") ? presc.get("created_at").getAsString() : "";
                        String rxId = "RX-" + (presc.has("id") ? presc.get("id").getAsString() : "0000");
                        String dateLabel = formatDateLabel(createdAt);
                        String initials = getInitials(patientName);
                        String dbId = presc.has("id") ? presc.get("id").getAsString() : "0";
                        String rawStatus = presc.has("status") && !presc.get("status").isJsonNull() ? presc.get("status").getAsString() : "";
                        String statusStr = "DISPENSED".equalsIgnoreCase(rawStatus) ? "Dispensed" : "Pending";

                        items.add(new com.simats.diasrx.models.DashboardActivityItem(dbId, patientName, rxId + " • " + dateLabel, statusStr, initials));
                    }
                    
                    if (items.isEmpty()) {
                        binding.rvRecentActivity.setAdapter(null);
                    } else {
                        binding.rvRecentActivity.setAdapter(new com.simats.diasrx.adapters.DashboardActivityAdapter(getContext(), items));
                    }
                }
            }
            @Override
            public void onFailure(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call, Throwable t) {}
        });
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "PA";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        return name.substring(0, Math.min(2, name.length())).toUpperCase();
    }

    private String formatDateLabel(String isoDate) {
        if (isoDate == null || isoDate.isEmpty()) return "Recently";
        try {
            String cleanIso = isoDate.replace(" ", "T");
            if (cleanIso.contains(".")) cleanIso = cleanIso.split("\\.")[0];
            if (cleanIso.endsWith("Z")) cleanIso = cleanIso.substring(0, cleanIso.length() - 1);
            if (cleanIso.length() > 19) cleanIso = cleanIso.substring(0, 19);

            java.text.SimpleDateFormat inputFormat = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            inputFormat.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            java.util.Date date = inputFormat.parse(cleanIso);
            
            java.text.SimpleDateFormat timeFormat = new java.text.SimpleDateFormat("hh:mm aa", java.util.Locale.US);
            timeFormat.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
            String timePart = timeFormat.format(date);
            
            java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            dateFormat.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
            String datePart = dateFormat.format(date);
            
            java.util.Calendar cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
            String todayStr = dateFormat.format(cal.getTime());
            cal.add(java.util.Calendar.DATE, -1);
            String yesterdayStr = dateFormat.format(cal.getTime());

            if (datePart.equals(todayStr)) return "Today, " + timePart;
            if (datePart.equals(yesterdayStr)) return "Yesterday, " + timePart;
            return datePart + ", " + timePart;
        } catch (Exception e) {
            return isoDate;
        }
    }

    private void setupClickListeners() {
        binding.ivDoctorAvatar.setOnClickListener(v -> {
            startActivity(new android.content.Intent(requireActivity(), com.simats.diasrx.DoctorSettingsActivity.class));
        });
        binding.tvViewAll.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(requireActivity(), com.simats.diasrx.PrescriptionHistoryActivity.class);
            intent.putExtra("filter_status", "ALL");
            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
