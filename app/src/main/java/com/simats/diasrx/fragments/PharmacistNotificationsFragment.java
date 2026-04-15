package com.simats.diasrx.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.simats.diasrx.R;
import com.simats.diasrx.adapters.PharmacistNotificationAdapter;
import com.simats.diasrx.models.DoctorNotification;
import com.simats.diasrx.network.ApiClient;
import com.simats.diasrx.network.ApiInterface;
import com.simats.diasrx.network.SessionManager;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Collections;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PharmacistNotificationsFragment extends Fragment {

    private RecyclerView rvNotifications;
    private ProgressBar progressBar;
    private LinearLayout llEmptyState;
    private PharmacistNotificationAdapter adapter;
    private List<DoctorNotification> notificationList = new ArrayList<>();
    private ApiInterface apiInterface;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pharmacist_notifications, container, false);
        
        sessionManager = new SessionManager(getContext());
        apiInterface = ApiClient.getClient(getContext()).create(ApiInterface.class);

        rvNotifications = view.findViewById(R.id.rvNotifications);
        progressBar = view.findViewById(R.id.progressBar);
        llEmptyState = view.findViewById(R.id.llEmptyState);
        
        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new PharmacistNotificationAdapter(getContext(), notificationList);
        rvNotifications.setAdapter(adapter);

        fetchNotifications();

        view.findViewById(R.id.tvMarkAllRead).setOnClickListener(v -> {
            for (DoctorNotification notif : notificationList) {
                notif.setUnread(false);
            }
            adapter.notifyDataSetChanged();
            showCustomSuccessSnackbar(view, "All caught up!");
        });

        // Profile icon click
        android.view.View cvProfile = view.findViewById(R.id.cvProfile);
        android.view.View ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar);
        android.view.View.OnClickListener profileClickListener = v -> {
            startActivity(new android.content.Intent(getContext(), com.simats.diasrx.PharmacistProfileActivity.class));
        };
        if (cvProfile != null) cvProfile.setOnClickListener(profileClickListener);
        if (ivProfileAvatar != null) ivProfileAvatar.setOnClickListener(profileClickListener);
        
        refreshProfileUI(view);
        
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchNotifications();
        if (getView() != null) refreshProfileUI(getView());
    }

    private void refreshProfileUI(View view) {
        android.widget.ImageView ivAvatar = view.findViewById(R.id.ivProfileAvatar);
        if (ivAvatar != null) {
            com.simats.diasrx.utils.ImageUtils.loadAvatar(getContext(), ivAvatar, sessionManager.getAvatar());
        }
    }

    private void fetchNotifications() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (rvNotifications != null) rvNotifications.setVisibility(View.GONE);
        if (llEmptyState != null) llEmptyState.setVisibility(View.GONE);

        // Fetch Prescription History
        apiInterface.getPrescriptionHistory().enqueue(new Callback<List<JsonObject>>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                List<JsonObject> prescriptions = response.isSuccessful() ? response.body() : null;
                
                // Now fetch patients
                fetchPatientsAndCombine(prescriptions);
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                fetchPatientsAndCombine(null);
            }
        });
    }

    private void fetchPatientsAndCombine(List<JsonObject> prescriptions) {
        apiInterface.getPatients().enqueue(new Callback<List<JsonObject>>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                List<JsonObject> patients = response.isSuccessful() ? response.body() : null;
                processData(prescriptions, patients);
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                processData(prescriptions, null);
            }
        });
    }

    private void processData(List<JsonObject> prescriptions, List<JsonObject> patients) {
        if (getActivity() == null) return;

        notificationList.clear();
        Set<String> uniqueIds = new HashSet<>();

        // 1. Process Prescriptions
        if (prescriptions != null) {
            for (JsonObject p : prescriptions) {
                String status = p.has("status") && !p.get("status").isJsonNull() ? p.get("status").getAsString().toUpperCase() : "PENDING";
                
                // Re-validate status requirement: Only PENDING/CREATED or DISPENSED
                if (!status.equals("CREATED") && !status.equals("PENDING") && !status.equals("DISPENSED")) continue;

                String patientName = p.has("patient_name") && !p.get("patient_name").isJsonNull() ? p.get("patient_name").getAsString() : "Patient";
                String pid = p.has("patient_display_id") && !p.get("patient_display_id").isJsonNull() ? p.get("patient_display_id").getAsString() : "N/A";
                String dateStr = null;
                if (p.has("iso_created_at") && !p.get("iso_created_at").isJsonNull()) {
                    dateStr = p.get("iso_created_at").getAsString();
                } else if (p.has("created_at") && !p.get("created_at").isJsonNull()) {
                    dateStr = p.get("created_at").getAsString();
                }
                
                long timestamp = parseTimestamp(dateStr);
                String relativeTime = formatRelativeTime(timestamp);
                String id = p.has("id") && !p.get("id").isJsonNull() ? p.get("id").getAsString() : String.valueOf(System.currentTimeMillis());
                String uniqueId = "rx-" + id;

                if (uniqueIds.contains(uniqueId)) continue;
                uniqueIds.add(uniqueId);

                if (status.equals("CREATED") || status.equals("PENDING")) {
                    notificationList.add(new DoctorNotification(
                            uniqueId,
                            "New Prescription Issued",
                            "Rx for " + patientName + " (OPD #" + pid + ") is ready for dispensing.",
                            relativeTime, timestamp, true,
                            android.R.drawable.ic_menu_add, R.drawable.bg_badge_teal,
                            R.color.colorTeal, R.color.colorTeal));
                } else if (status.equals("DISPENSED")) {
                    notificationList.add(new DoctorNotification(
                            uniqueId,
                            "Prescription Dispensed",
                            "Rx for " + patientName + " was dispensed successfully.",
                            relativeTime, timestamp, false,
                            android.R.drawable.ic_menu_edit, R.drawable.bg_badge_grey,
                            android.R.color.darker_gray, android.R.color.darker_gray));
                }
            }
        }

        // 2. Process Patients
        if (patients != null) {
            for (JsonObject p : patients) {
                boolean isVisited = p.has("is_visited") && !p.get("is_visited").isJsonNull() && p.get("is_visited").getAsInt() == 1;
                if (!isVisited) {
                    String name = p.has("name") && !p.get("name").isJsonNull() ? p.get("name").getAsString() : "New Patient";
                    String pid = p.has("pid") && !p.get("pid").isJsonNull() ? p.get("pid").getAsString() : "N/A";
                    String dateStr = null;
                    if (p.has("updated_at") && !p.get("updated_at").isJsonNull()) {
                        dateStr = p.get("updated_at").getAsString();
                    } else if (p.has("created_at") && !p.get("created_at").isJsonNull()) {
                        dateStr = p.get("created_at").getAsString();
                    } else if (p.has("formatted_date") && !p.get("formatted_date").isJsonNull()) {
                        dateStr = p.get("formatted_date").getAsString();
                    }

                    long timestamp = parseTimestamp(dateStr);
                    String relativeTime = formatRelativeTime(timestamp);
                    String id = p.has("id") && !p.get("id").isJsonNull() ? p.get("id").getAsString() : String.valueOf(System.currentTimeMillis());
                    String uniqueId = "pt-" + id;

                    if (uniqueIds.contains(uniqueId)) continue;
                    uniqueIds.add(uniqueId);

                    notificationList.add(new DoctorNotification(
                            uniqueId,
                            "New Patient Registered",
                            name + " (" + pid + ") has been added to the system.",
                            relativeTime, timestamp, true,
                            android.R.drawable.ic_menu_my_calendar, R.drawable.bg_badge_light_blue,
                            R.color.colorSecondary, R.color.colorSecondary));
                }
            }
        }

        // Sort by timestamp descending
        Collections.sort(notificationList, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

        if (progressBar != null) progressBar.setVisibility(View.GONE);
        
        if (notificationList.isEmpty()) {
            if (llEmptyState != null) llEmptyState.setVisibility(View.VISIBLE);
            if (rvNotifications != null) rvNotifications.setVisibility(View.GONE);
        } else {
            if (llEmptyState != null) llEmptyState.setVisibility(View.GONE);
            if (rvNotifications != null) rvNotifications.setVisibility(View.VISIBLE);
            adapter.notifyDataSetChanged();
        }
    }

    private long parseTimestamp(String dateStr) {
        if (dateStr == null || dateStr.equals("N/A")) return System.currentTimeMillis();
        try {
            // Flexible parsing for ISO or MySQL formats
            if (dateStr.length() > 10 && dateStr.contains("T")) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US);
                sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                return sdf.parse(dateStr).getTime();
            } else if (dateStr.length() > 10 && dateStr.contains(" ")) {
                java.text.SimpleDateFormat sdf2 = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
                return sdf2.parse(dateStr).getTime();
            } else {
                // Try d MMM yyyy parsing (e.g. 05 Apr 2026)
                 java.text.SimpleDateFormat sdf3 = new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US);
                 return sdf3.parse(dateStr).getTime();
            }
        } catch (Exception e) {
            return System.currentTimeMillis();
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

    private void showCustomSuccessSnackbar(View parentView, String message) {
        com.google.android.material.snackbar.Snackbar snackbar = com.google.android.material.snackbar.Snackbar.make(
                parentView, "", com.google.android.material.snackbar.Snackbar.LENGTH_SHORT);
        
        com.google.android.material.snackbar.Snackbar.SnackbarLayout snackLayout = (com.google.android.material.snackbar.Snackbar.SnackbarLayout) snackbar.getView();
        snackLayout.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        
        View customView = getLayoutInflater().inflate(R.layout.layout_notif_success_toast, null);
        
        // Ensure the width is set to wrap_content and it's centered
        android.view.View view = snackLayout;
        android.widget.FrameLayout.LayoutParams params = (android.widget.FrameLayout.LayoutParams) view.getLayoutParams();
        params.width = android.widget.FrameLayout.LayoutParams.WRAP_CONTENT;
        params.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL;
        params.bottomMargin = (int) (80 * getResources().getDisplayMetrics().density); // Position it above the bottom nav
        view.setLayoutParams(params);
        
        snackLayout.addView(customView, 0);
        snackbar.show();
    }
}
