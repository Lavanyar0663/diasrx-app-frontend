package com.simats.diasrx.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.simats.diasrx.databinding.FragmentDoctorNotificationsBinding;

public class DoctorNotificationsFragment extends Fragment {

    private FragmentDoctorNotificationsBinding binding;
    private com.simats.diasrx.network.SessionManager sessionManager;
    private com.simats.diasrx.network.ApiInterface apiInterface;
    private java.util.List<com.simats.diasrx.models.DoctorNotification> notificationList = new java.util.ArrayList<>();
    private com.simats.diasrx.adapters.DoctorNotificationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentDoctorNotificationsBinding.inflate(inflater, container, false);
        sessionManager = new com.simats.diasrx.network.SessionManager(getContext());
        apiInterface = com.simats.diasrx.network.ApiClient.getClient(getContext()).create(com.simats.diasrx.network.ApiInterface.class);

        setupRecyclerView();
        refreshProfileUI();
        fetchNotifications();

        binding.ivBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                com.google.android.material.bottomnavigation.BottomNavigationView bottomNav =
                        getActivity().findViewById(com.simats.diasrx.R.id.bottom_navigation);
                if (bottomNav != null) {
                    bottomNav.setSelectedItemId(com.simats.diasrx.R.id.nav_dashboard);
                } else {
                    getActivity().getSupportFragmentManager().beginTransaction()
                            .replace(com.simats.diasrx.R.id.fragment_container, new DoctorDashboardFragment())
                            .commit();
                }
            }
        });

        binding.tvClear.setOnClickListener(v -> {
            for (com.simats.diasrx.models.DoctorNotification notif : notificationList) {
                notif.setUnread(false);
            }
            if (binding.rvNotifications.getAdapter() != null) {
                binding.rvNotifications.getAdapter().notifyDataSetChanged();
            }
            android.widget.Toast.makeText(getContext(), "All caught up!", android.widget.Toast.LENGTH_SHORT).show();
        });

        binding.ivDoctorAvatar.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(getContext(),
                    com.simats.diasrx.DoctorSettingsActivity.class);
            startActivity(intent);
        });

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshProfileUI();
        fetchNotifications();
    }

    private void refreshProfileUI() {
        String avatarUrl = sessionManager.getAvatar();
        com.simats.diasrx.utils.ImageUtils.loadAvatar(getContext(), binding.ivDoctorAvatar, avatarUrl);
    }

    private void setupRecyclerView() {
        binding.rvNotifications.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(getContext()));
        adapter = new com.simats.diasrx.adapters.DoctorNotificationAdapter(getContext(), notificationList);
        binding.rvNotifications.setAdapter(adapter);
    }

    private void fetchNotifications() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.rvNotifications.setVisibility(View.GONE);
        binding.llEmptyState.setVisibility(View.GONE);

        String doctorId = sessionManager.getUserId();

        // Chain the API calls: Prescriptions then Patients
        apiInterface.getPrescriptionsByDoctor(doctorId).enqueue(new retrofit2.Callback<java.util.List<com.google.gson.JsonObject>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call, retrofit2.Response<java.util.List<com.google.gson.JsonObject>> response) {
                java.util.List<com.google.gson.JsonObject> prescriptions = response.isSuccessful() ? response.body() : null;
                
                // Now fetch patients
                fetchPatientsAndCombine(prescriptions);
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call, Throwable t) {
                fetchPatientsAndCombine(null);
            }
        });
    }

    private void fetchPatientsAndCombine(java.util.List<com.google.gson.JsonObject> prescriptions) {
        apiInterface.getPatients().enqueue(new retrofit2.Callback<java.util.List<com.google.gson.JsonObject>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call, retrofit2.Response<java.util.List<com.google.gson.JsonObject>> response) {
                java.util.List<com.google.gson.JsonObject> patients = response.isSuccessful() ? response.body() : null;
                processData(prescriptions, patients);
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.List<com.google.gson.JsonObject>> call, Throwable t) {
                processData(prescriptions, null);
            }
        });
    }

    private void processData(java.util.List<com.google.gson.JsonObject> prescriptions, java.util.List<com.google.gson.JsonObject> patients) {
        if (getActivity() == null) return;

        notificationList.clear();

        // 1. Process Prescriptions
        if (prescriptions != null) {
            for (com.google.gson.JsonObject p : prescriptions) {
                String status = p.has("status") ? p.get("status").getAsString().toUpperCase() : "PENDING";
                String patientName = p.has("patient_name") ? p.get("patient_name").getAsString() : "Patient";
                String pid = p.has("patient_display_id") ? p.get("patient_display_id").getAsString() : "N/A";
                String dateStr = p.has("iso_created_at") ? p.get("iso_created_at").getAsString() : null;
                
                long timestamp = parseTimestamp(dateStr);
                String relativeTime = formatRelativeTime(timestamp);
                String uniqueId = "rx-" + (p.has("id") ? p.get("id").getAsString() : System.currentTimeMillis());

                if (status.equals("CREATED") || status.equals("PENDING") || status.equals("ISSUED")) {
                    notificationList.add(new com.simats.diasrx.models.DoctorNotification(
                            uniqueId,
                            "Prescription Pending",
                            "Rx for " + patientName + " (OPD #" + pid + ") is awaiting dispensing.",
                            relativeTime, timestamp, true,
                            android.R.drawable.ic_menu_add, com.simats.diasrx.R.drawable.bg_badge_teal,
                            com.simats.diasrx.R.color.colorTeal, com.simats.diasrx.R.color.colorTeal));
                } else if (status.equals("DISPENSED")) {
                    notificationList.add(new com.simats.diasrx.models.DoctorNotification(
                            uniqueId,
                            "Prescription Dispensed",
                            "Rx for " + patientName + " has been dispensed successfully.",
                            relativeTime, timestamp, false,
                            android.R.drawable.ic_menu_edit, com.simats.diasrx.R.drawable.bg_badge_grey,
                            android.R.color.darker_gray, android.R.color.darker_gray));
                }
            }
        }

        // 2. Process Patients
        if (patients != null) {
            for (com.google.gson.JsonObject p : patients) {
                boolean isVisited = p.has("is_visited") && p.get("is_visited").getAsInt() == 1;
                if (!isVisited) {
                    String name = p.has("name") ? p.get("name").getAsString() : "New Patient";
                    String pid = p.has("pid") ? p.get("pid").getAsString() : "N/A";
                    String dateStr = p.has("created_at") ? p.get("created_at").getAsString() : null;

                    long timestamp = parseTimestamp(dateStr);
                    String relativeTime = formatRelativeTime(timestamp);
                    String uniqueId = "pt-" + (p.has("id") ? p.get("id").getAsString() : System.currentTimeMillis());

                    notificationList.add(new com.simats.diasrx.models.DoctorNotification(
                            uniqueId,
                            "New Patient Registered",
                            name + " (" + pid + ") has been added to your department.",
                            relativeTime, timestamp, true,
                            android.R.drawable.ic_menu_my_calendar, com.simats.diasrx.R.drawable.bg_badge_light_blue,
                            com.simats.diasrx.R.color.colorSecondary, com.simats.diasrx.R.color.colorSecondary));
                }
            }
        }

        // Sort by timestamp descending
        java.util.Collections.sort(notificationList, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

        // Add Section Headers (Optional but nice)
        // for (int i = 0 ; i < notificationList.size(); i++) ... // omitted for brevity per user rules

        binding.progressBar.setVisibility(View.GONE);
        if (notificationList.isEmpty()) {
            binding.llEmptyState.setVisibility(View.VISIBLE);
            binding.rvNotifications.setVisibility(View.GONE);
        } else {
            binding.llEmptyState.setVisibility(View.GONE);
            binding.rvNotifications.setVisibility(View.VISIBLE);
            adapter.notifyDataSetChanged();
        }
    }

    private long parseTimestamp(String dateStr) {
        if (dateStr == null) return System.currentTimeMillis();
        try {
            // Flexible parsing for ISO or MySQL formats
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US);
            sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return sdf.parse(dateStr).getTime();
        } catch (Exception e) {
             try {
                java.text.SimpleDateFormat sdf2 = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
                return sdf2.parse(dateStr).getTime();
            } catch (Exception e2) {
                return System.currentTimeMillis();
            }
        }
    }

    private String formatRelativeTime(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        long mins = diff / 60000;
        long hours = mins / 60;
        long days = hours / 24;

        if (mins < 1) return "Just now";
        if (mins < 60) return mins + "m ago";
        if (hours < 24) return hours + "h ago";
        if (days < 7) return days + "d ago";
        
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM dd", java.util.Locale.US);
        return sdf.format(new java.util.Date(timestamp));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
