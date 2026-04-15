package com.simats.diasrx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;
import com.simats.diasrx.databinding.ActivitySetPasswordBinding;
import com.simats.diasrx.network.ApiClient;
import com.simats.diasrx.network.ApiInterface;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SetPasswordActivity extends AppCompatActivity {

    private ActivitySetPasswordBinding binding;
    private String userEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySetPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Get email from intent
        userEmail = getIntent().getStringExtra("email");
        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "Email missing. Please login again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnSubmit.setOnClickListener(v -> handleSetPassword());
    }

    private void handleSetPassword() {
        String password = binding.etPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();

        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);

        if (password.isEmpty()) {
            binding.tilPassword.setError("Password is required");
            return;
        }

        if (password.length() < 6 || password.length() > 20) {
            binding.tilPassword.setError("Password must be between 6 and 20 characters");
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Passwords do not match");
            return;
        }

        binding.btnSubmit.setEnabled(false);
        binding.btnSubmit.setText("Setting Password...");

        JsonObject request = new JsonObject();
        request.addProperty("email", userEmail);
        request.addProperty("password", password);

        ApiInterface apiInterface = ApiClient.getClient(this).create(ApiInterface.class);
        apiInterface.setPassword(request).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                binding.btnSubmit.setEnabled(true);
                binding.btnSubmit.setText("Set Password");

                if (response.isSuccessful()) {
                    Toast.makeText(SetPasswordActivity.this, "Password set successfully! Please login.", Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(SetPasswordActivity.this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    String errorMsg = "Failed to set password";
                    try {
                        if (response.errorBody() != null) {
                            JsonObject errObj = com.google.gson.JsonParser.parseString(response.errorBody().string()).getAsJsonObject();
                            if (errObj.has("message")) errorMsg = errObj.get("message").getAsString();
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                    Toast.makeText(SetPasswordActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                binding.btnSubmit.setEnabled(true);
                binding.btnSubmit.setText("Set Password");
                Toast.makeText(SetPasswordActivity.this, "Network Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
