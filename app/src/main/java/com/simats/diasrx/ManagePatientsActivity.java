package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.JsonObject;
import com.simats.diasrx.adapters.PatientAdapter;
import com.simats.diasrx.databinding.ActivityManagePatientsBinding;
import com.simats.diasrx.models.Patient;
import com.simats.diasrx.network.ApiClient;
import com.simats.diasrx.network.ApiInterface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ManagePatientsActivity extends AppCompatActivity {

    private static final String TAG = "ManagePatients";

    private ActivityManagePatientsBinding binding;
    private PatientAdapter adapter;
    private ApiInterface apiInterface;

    // ─── Priority Overrides ───────────────────────────────────────────────────────
    // Key   = patient name (trimmed, lowercase)
    // Value = target doctor name stripped of "Dr." prefix (trimmed, lowercase)
    // These assignments are ALWAYS enforced regardless of department.
    private static final Map<String, String> PRIORITY_MAP = new HashMap<String, String>() {{
        put("vivek sharma",  "arjun raman");
        put("shalini gupta", "arjun raman");
    }};

    // ─── Lifecycle ────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManagePatientsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        apiInterface = ApiClient.getClient(this).create(ApiInterface.class);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.rvPatients.setLayoutManager(new LinearLayoutManager(this));

        binding.etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) adapter.getFilter().filter(s);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        binding.fabAdd.setOnClickListener(v ->
                startActivity(new Intent(this, NewPatientActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDoctorsThenPatients();
    }

    // ─── Step 1: Fetch all active doctors ────────────────────────────────────────

    private void loadDoctorsThenPatients() {
        apiInterface.getDoctors().enqueue(new Callback<List<JsonObject>>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call,
                                   Response<List<JsonObject>> response) {
                List<JsonObject> doctors = (response.isSuccessful() && response.body() != null)
                        ? response.body()
                        : new ArrayList<>();
                loadAndAutoAssignPatients(doctors);
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                Log.w(TAG, "Doctor fetch failed, proceeding without assignment: " + t.getMessage());
                // Still load patients even if doctors list is unavailable
                loadAndAutoAssignPatients(new ArrayList<>());
            }
        });
    }

    // ─── Step 2: Fetch patients, determine who needs assignment ──────────────────

    private void loadAndAutoAssignPatients(List<JsonObject> doctors) {
        apiInterface.getPatients().enqueue(new Callback<List<JsonObject>>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call,
                                   Response<List<JsonObject>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(ManagePatientsActivity.this,
                            "No patient records found.", Toast.LENGTH_SHORT).show();
                    return;
                }

                List<JsonObject> patientJsons = response.body();

                // Build load map: doctor_id (doctors-table PK) → current patient count
                // Admin /api/admin/doctors returns: { user_id, doctor_id, name, department, ... }
                Map<Integer, Integer> loadMap = new HashMap<>();
                for (JsonObject doc : doctors) {
                    if (doc.has("doctor_id") && !doc.get("doctor_id").isJsonNull()) {
                        loadMap.put(doc.get("doctor_id").getAsInt(), 0);
                    }
                }

                // Seed load map with existing patient assignments
                for (JsonObject p : patientJsons) {
                    if (p.has("doctor_id") && !p.get("doctor_id").isJsonNull()) {
                        int docId = p.get("doctor_id").getAsInt();
                        loadMap.put(docId, loadMap.getOrDefault(docId, 0) + 1);
                    }
                }

                // Collect patients that need (re-)assignment
                List<JsonObject> toAssign = new ArrayList<>();
                for (JsonObject p : patientJsons) {
                    if (needsAssign(p)) {
                        toAssign.add(p);
                    }
                }

                Log.d(TAG, "Total patients: " + patientJsons.size()
                        + " | Needs assignment: " + toAssign.size());

                if (toAssign.isEmpty() || doctors.isEmpty()) {
                    renderAdapter(patientJsons);
                } else {
                    processAssignments(toAssign, 0, doctors, loadMap, patientJsons);
                }
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                Toast.makeText(ManagePatientsActivity.this,
                        "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ─── Decide whether a patient needs (re-)assignment ──────────────────────────

    private boolean needsAssign(JsonObject p) {
        // Always assign if no doctor_id at all
        boolean isUnassigned = !p.has("doctor_id") || p.get("doctor_id").isJsonNull();
        if (isUnassigned) return true;

        // For priority patients: reassign only if currently on the WRONG doctor
        String patientName = getString(p, "name").trim().toLowerCase();
        if (PRIORITY_MAP.containsKey(patientName)) {
            String targetDoc  = PRIORITY_MAP.get(patientName);         // "arjun raman"
            String currentDoc = getString(p, "doctor_name")
                    .toLowerCase()
                    .replaceAll("^dr\\.?\\s*", "")
                    .trim();
            return !currentDoc.contains(targetDoc);
        }

        return false;
    }

    // ─── Determine the best doctor for a patient ─────────────────────────────────

    private JsonObject resolveDoctor(JsonObject patient,
                                     List<JsonObject> doctors,
                                     Map<Integer, Integer> loadMap) {
        String patientName = getString(patient, "name").trim().toLowerCase();

        // Step 1 – Priority override (always wins, regardless of department)
        if (PRIORITY_MAP.containsKey(patientName)) {
            String target = PRIORITY_MAP.get(patientName); // e.g. "arjun raman"
            for (JsonObject doc : doctors) {
                String docName = getString(doc, "name")
                        .toLowerCase()
                        .replaceAll("^dr\\.?\\s*", "")
                        .trim();
                if (docName.equals(target) || docName.contains(target)) {
                    return doc;
                }
            }
        }

        // Step 2 – Department-based, load-balanced assignment
        // Admin getDoctors returns BOTH u.department AND d.specialization.
        // Check both fields simultaneously — either one matching is sufficient.
        String patientDept = getString(patient, "department").trim().toLowerCase();

        List<JsonObject> deptDoctors = new ArrayList<>();
        if (!patientDept.isEmpty()) {
            for (JsonObject doc : doctors) {
                String dField = getString(doc, "department").trim().toLowerCase();
                String sField = getString(doc, "specialization").trim().toLowerCase();

                boolean deptMatch =
                        (!dField.isEmpty() && (dField.equals(patientDept)
                                || dField.contains(patientDept)
                                || patientDept.contains(dField)))
                        ||
                        (!sField.isEmpty() && (sField.equals(patientDept)
                                || sField.contains(patientDept)
                                || patientDept.contains(sField)));

                if (deptMatch) deptDoctors.add(doc);
            }
        }

        if (!deptDoctors.isEmpty()) {
            // Pick the doctor with the fewest current patients (load balance)
            return leastLoaded(deptDoctors, loadMap);
        }

        // Step 3 – Global fallback: NO department match found.
        // Assign the globally least-loaded doctor so the patient is NEVER left
        // unassigned. This covers edge cases where dept data is inconsistent.
        Log.w(TAG, "No dept-matched doctor for \"" + getString(patient, "name")
                + "\" (dept=" + patientDept + "). Using global fallback.");
        return doctors.isEmpty() ? null : leastLoaded(doctors, loadMap);
    }

    /** Return the doctor with the fewest patients from the given list. */
    private JsonObject leastLoaded(List<JsonObject> candidates,
                                   Map<Integer, Integer> loadMap) {
        JsonObject best = candidates.get(0);
        int bestLoad = loadMap.getOrDefault(getDoctorPK(best), 0);
        for (JsonObject doc : candidates) {
            int load = loadMap.getOrDefault(getDoctorPK(doc), 0);
            if (load < bestLoad) {
                best = doc;
                bestLoad = load;
            }
        }
        return best;
    }


    // ─── Serial assignment loop (recursive to keep load map accurate) ─────────────

    private void processAssignments(List<JsonObject> toAssign, int index,
                                    List<JsonObject> doctors,
                                    Map<Integer, Integer> loadMap,
                                    List<JsonObject> allPatients) {
        if (index >= toAssign.size()) {
            // All assignments attempted → render
            renderAdapter(allPatients);
            return;
        }

        JsonObject patient = toAssign.get(index);
        JsonObject doctor  = resolveDoctor(patient, doctors, loadMap);

        // Skip if no suitable doctor found
        if (doctor == null) {
            Log.w(TAG, "No matching doctor for patient: " + getString(patient, "name"));
            processAssignments(toAssign, index + 1, doctors, loadMap, allPatients);
            return;
        }

        int doctorPK = getDoctorPK(doctor);
        if (doctorPK < 0) {
            processAssignments(toAssign, index + 1, doctors, loadMap, allPatients);
            return;
        }

        // Patient must have a DB id for the PATCH endpoint
        if (!patient.has("id") || patient.get("id").isJsonNull()) {
            processAssignments(toAssign, index + 1, doctors, loadMap, allPatients);
            return;
        }
        int patientId  = patient.get("id").getAsInt();
        String docName = getString(doctor, "name");

        // PATCH /api/patients/{id}/assign  with body { "doctor_id": doctorPK }
        JsonObject body = new JsonObject();
        body.addProperty("doctor_id", doctorPK);

        Log.d(TAG, "Assigning patient " + patientId
                + " (\"" + getString(patient, "name") + "\") → doctor_id=" + doctorPK
                + " (\"" + docName + "\")");

        apiInterface.assignPatientDoctor(patientId, body)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                        if (response.isSuccessful()) {
                            // Update load map so next iteration stays accurate
                            loadMap.put(doctorPK, loadMap.getOrDefault(doctorPK, 0) + 1);
                            // Patch the in-memory JSON for immediate UI update
                            patient.addProperty("doctor_id",   doctorPK);
                            patient.addProperty("doctor_name", docName);
                            Log.d(TAG, "✓ Assigned doctor_id=" + doctorPK
                                    + " to patient " + patientId);
                        } else {
                            Log.w(TAG, "Assignment failed for patient " + patientId
                                    + " — HTTP " + response.code());
                        }
                        // Always continue to next patient
                        processAssignments(toAssign, index + 1, doctors, loadMap, allPatients);
                    }

                    @Override
                    public void onFailure(Call<JsonObject> call, Throwable t) {
                        Log.w(TAG, "Network error assigning patient " + patientId
                                + ": " + t.getMessage());
                        // Continue even on failure — never crash
                        processAssignments(toAssign, index + 1, doctors, loadMap, allPatients);
                    }
                });
    }

    // ─── Build Patient model list and push to adapter ─────────────────────────────

    private void renderAdapter(List<JsonObject> patientJsons) {
        List<Patient> patients = new ArrayList<>();

        for (JsonObject obj : patientJsons) {
            String name         = getString(obj, "name",         "Unknown");
            String pid          = getString(obj, "pid",          "PID-0000");
            String age          = getString(obj, "age",          "N/A");
            String gender       = obj.has("pat_gender") && !obj.get("pat_gender").isJsonNull()
                                    ? obj.get("pat_gender").getAsString()
                                    : getString(obj, "gender", "N/A");
            String phone        = obj.has("phone") && !obj.get("phone").isJsonNull()
                                    ? obj.get("phone").getAsString()
                                    : getString(obj, "mobile", "N/A");
            String email        = getString(obj, "email",        "N/A");
            String address      = getString(obj, "address",      "N/A");
            String blood        = getString(obj, "blood_group",  "N/A");
            String dob          = getString(obj, "dob",          "N/A");
            String dept         = getString(obj, "department",   "General");
            String fDate        = getString(obj, "formatted_date", "N/A");

            // Build doctor display name — NEVER show "None"
            String rawDocName = getString(obj, "doctor_name", "").trim();
            String docDisplay;
            if (!rawDocName.isEmpty()) {
                String lower = rawDocName.toLowerCase();
                docDisplay = (lower.startsWith("dr.") || lower.startsWith("dr "))
                        ? rawDocName
                        : "Dr. " + rawDocName;
            } else {
                // Edge case: no dept-matched doctor available — show pending state
                docDisplay = "Pending Assignment";
            }

            patients.add(new Patient(
                    name, dept, pid,
                    age + " / " + gender,
                    fDate,
                    age, gender, blood, dob,
                    phone, email, address,
                    docDisplay, fDate
            ));
        }

        adapter = new PatientAdapter(ManagePatientsActivity.this, patients);
        binding.rvPatients.setAdapter(adapter);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

    /** Extract a String field from a JsonObject safely. */
    private String getString(JsonObject obj, String key) {
        return getString(obj, key, "");
    }

    private String getString(JsonObject obj, String key, String fallback) {
        if (obj != null && obj.has(key) && !obj.get(key).isJsonNull()) {
            String val = obj.get(key).getAsString().trim();
            return val.isEmpty() ? fallback : val;
        }
        return fallback;
    }

    /** Safely get the doctors-table PK from a doctor JsonObject. Returns -1 on failure. */
    private int getDoctorPK(JsonObject doc) {
        if (doc == null || !doc.has("doctor_id") || doc.get("doctor_id").isJsonNull()) return -1;
        try { return doc.get("doctor_id").getAsInt(); }
        catch (Exception e) { return -1; }
    }
}
