package com.simats.diasrx.network;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "DiasRxSession";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_ROLE = "user_role";
    private static final String KEY_NAME = "user_name";
    private static final String KEY_PHONE = "user_phone";
    private static final String KEY_TITLE = "user_title";
    private static final String KEY_SPEC = "user_spec";
    private static final String KEY_AVATAR = "user_avatar";
    private static final String KEY_DOCTOR_ID = "doctor_id";
    private static final String KEY_PHARM_ID = "pharm_id";
    private static final String KEY_2FA = "2fa_enabled";
    private static final String KEY_NOTIF_DOCTOR_PHARM = "notif_doctor_pharm";
    private static final String KEY_NOTIF_WHATSAPP = "notif_whatsapp";
    private static final String KEY_NOTIF_EMAIL = "notif_email";
    private static final String KEY_NOTIF_SECURITY = "notif_security";
    private static final String KEY_NOTIF_DB_LATENCY = "notif_db_latency";
    private static final String KEY_NOTIF_STAFF_ONBOARDING = "notif_staff_onboarding";

    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    public void saveSession(String token, String userId, String email, String role, String name, String phone, String title, String spec) {
        editor.putString(KEY_TOKEN, token);
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_ROLE, role);
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_PHONE, phone);
        editor.putString(KEY_TITLE, title);
        editor.putString(KEY_SPEC, spec);
        editor.apply();
    }

    public void updateProfile(String name, String phone, String title, String spec, String avatar) {
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_PHONE, phone);
        editor.putString(KEY_TITLE, title);
        editor.putString(KEY_SPEC, spec);
        editor.putString(KEY_AVATAR, avatar);
        editor.apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    public String getUserEmail() {
        return getEmail();
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, null);
    }

    public void setDoctorId(String id) {
        editor.putString(KEY_DOCTOR_ID, id);
        editor.apply();
    }

    public String getDoctorId() {
        return prefs.getString(KEY_DOCTOR_ID, null);
    }

    public void setPharmacistId(String id) {
        editor.putString(KEY_PHARM_ID, id);
        editor.apply();
    }

    public String getPharmacistId() {
        return prefs.getString(KEY_PHARM_ID, null);
    }

    public String getPhone() {
        return prefs.getString(KEY_PHONE, "Not available");
    }

    public String getTitle() {
        return prefs.getString(KEY_TITLE, "Pharmacist");
    }

    public String getSpec() {
        return prefs.getString(KEY_SPEC, "Generic Pharmacy");
    }

    public String getName() {
        return prefs.getString(KEY_NAME, null);
    }

    public String getUserName() {
        return getName();
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }

    public String getAvatar() { return prefs.getString(KEY_AVATAR, ""); }

    public void clearSession() {
        editor.clear();
        editor.apply();
    }

    // Settings Persistence
    public boolean is2FAEnabled() { return prefs.getBoolean(KEY_2FA, false); }
    public void set2FAEnabled(boolean enabled) { editor.putBoolean(KEY_2FA, enabled).apply(); }

    public void saveSettings(com.google.gson.JsonObject settings) {
        if (settings == null) return;
        
        set2FAEnabled(parseBool(settings, "isTwoFactorEnabled", false));
        setNotifDoctorPharm(parseBool(settings, "isNotificationsEnabled", true));
        setNotifWhatsApp(parseBool(settings, "isWhatsAppEnabled", true));
        setNotifEmail(parseBool(settings, "isEmailEnabled", false));
        setNotifSecurity(parseBool(settings, "isSecurityAlertsEnabled", true));
        setNotifDbLatency(parseBool(settings, "isLatencyEnabled", false));
        setNotifStaffOnboarding(parseBool(settings, "isOnboardingEnabled", true));
    }

    private boolean parseBool(com.google.gson.JsonObject json, String key, boolean defaultValue) {
        if (!json.has(key) || json.get(key).isJsonNull()) return defaultValue;
        com.google.gson.JsonElement element = json.get(key);
        if (element.isJsonPrimitive()) {
            com.google.gson.JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isBoolean()) return primitive.getAsBoolean();
            if (primitive.isNumber()) return primitive.getAsInt() == 1;
        }
        return defaultValue;
    }

    public boolean isNotifDoctorPharm() { return prefs.getBoolean(KEY_NOTIF_DOCTOR_PHARM, true); }
    public void setNotifDoctorPharm(boolean enabled) { editor.putBoolean(KEY_NOTIF_DOCTOR_PHARM, enabled).apply(); }

    public boolean isNotifWhatsApp() { return prefs.getBoolean(KEY_NOTIF_WHATSAPP, true); }
    public void setNotifWhatsApp(boolean enabled) { editor.putBoolean(KEY_NOTIF_WHATSAPP, enabled).apply(); }

    public boolean isNotifEmail() { return prefs.getBoolean(KEY_NOTIF_EMAIL, false); }
    public void setNotifEmail(boolean enabled) { editor.putBoolean(KEY_NOTIF_EMAIL, enabled).apply(); }

    public boolean isNotifSecurity() { return prefs.getBoolean(KEY_NOTIF_SECURITY, true); }
    public void setNotifSecurity(boolean enabled) { editor.putBoolean(KEY_NOTIF_SECURITY, enabled).apply(); }

    public boolean isNotifDbLatency() { return prefs.getBoolean(KEY_NOTIF_DB_LATENCY, false); }
    public void setNotifDbLatency(boolean enabled) { editor.putBoolean(KEY_NOTIF_DB_LATENCY, enabled).apply(); }

    public boolean isNotifStaffOnboarding() { return prefs.getBoolean(KEY_NOTIF_STAFF_ONBOARDING, true); }
    public void setNotifStaffOnboarding(boolean enabled) { editor.putBoolean(KEY_NOTIF_STAFF_ONBOARDING, enabled).apply(); }

    public void logout() {
        clearSession();
    }
}
