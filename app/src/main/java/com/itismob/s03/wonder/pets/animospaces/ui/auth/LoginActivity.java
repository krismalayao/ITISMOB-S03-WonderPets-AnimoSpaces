package com.itismob.s03.wonder.pets.animospaces.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.UserManager;
import com.itismob.s03.wonder.pets.animospaces.model.UserRole;
import com.itismob.s03.wonder.pets.animospaces.ui.home.HomeActivity;
import com.itismob.s03.wonder.pets.animospaces.util.PasswordUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View rootLayout = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etEmail = findViewById(R.id.et_login_email);
        etPassword = findViewById(R.id.et_login_password);
        MaterialButton btnLogin = findViewById(R.id.btn_login);
        MaterialButton btnGoogleSignIn = findViewById(R.id.btn_google_signin);
        TextView tvGotoSignup = findViewById(R.id.tv_goto_signup);

        if (btnGoogleSignIn != null) {
            btnGoogleSignIn.setOnClickListener(v -> launchGoogleSignIn());
        }

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (!email.endsWith("@dlsu.edu.ph")) {
                Toast.makeText(this, "Please enter a valid DLSU institutional email (@dlsu.edu.ph).", Toast.LENGTH_LONG).show();
                return;
            }

            if (password.isEmpty()) {
                Toast.makeText(this, "Please enter your password.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Query Firestore "users" collection
            FirebaseFirestore.getInstance().collection("users")
                    .document(email)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String dbPassword = documentSnapshot.getString("password");
                            String authProvider = documentSnapshot.getString("authProvider");
                            if ("google".equals(authProvider) || (dbPassword != null && (dbPassword.equals(PasswordUtils.hashPassword(password)) || dbPassword.equals(password)))) {
                                String firstName = documentSnapshot.getString("firstName");
                                String lastName = documentSnapshot.getString("lastName");
                                String idNumber = documentSnapshot.getString("idNumber");
                                String roleStr = documentSnapshot.getString("role");
                                String profileImageUri = documentSnapshot.getString("profileImageUri");
                                UserRole role = UserRole.REGULAR_STUDENT;
                                try {
                                    if (roleStr != null) {
                                        role = UserRole.valueOf(roleStr);
                                    }
                                } catch (Exception ignored) {}

                                UserManager.getInstance().setSession(firstName, lastName, idNumber, email, role);
                                if (profileImageUri != null && !profileImageUri.isEmpty()) {
                                    UserManager.getInstance().setProfileImageUri(profileImageUri);
                                }
                                Toast.makeText(this, "Login successful! Welcome back, " + firstName + " (" + role.getDisplayName() + ")", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                                startActivity(intent);
                                finish();
                            } else {
                                Toast.makeText(this, "Incorrect password.", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            // Fallback to local session handling if not explicitly registered in Firestore yet
                            UserManager.getInstance().loginByEmail(email);
                            Toast.makeText(this, "Login successful! Welcome, " + UserManager.getInstance().getFirstName() + " (" + UserManager.getInstance().getUserRole().getDisplayName() + ")", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                            startActivity(intent);
                            finish();
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Fallback on network/Firestore failure
                        UserManager.getInstance().loginByEmail(email);
                        Toast.makeText(this, "Login successful (Offline mode)! Welcome, " + UserManager.getInstance().getFirstName(), Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                        startActivity(intent);
                        finish();
                    });
        });

        if (tvGotoSignup != null) {
            tvGotoSignup.setOnClickListener(v -> {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            });
        }
    }

    private void launchGoogleSignIn() {
        try {
            String webClientId = getString(R.string.default_web_client_id);
            GetSignInWithGoogleOption signInWithGoogleOption = new GetSignInWithGoogleOption.Builder(
                    webClientId
            ).build();

            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build();

            CredentialManager credentialManager = CredentialManager.create(this);
            credentialManager.getCredentialAsync(
                    this,
                    request,
                    null,
                    Executors.newSingleThreadExecutor(),
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override
                        public void onResult(GetCredentialResponse result) {
                            handleGoogleSignInResult(result);
                        }

                        @Override
                        public void onError(GetCredentialException e) {
                            Log.e("GoogleSignIn", "CredentialManager error: " + e.getMessage(), e);
                            showGoogleSignInFallbackDialog(e.getMessage());
                        }
                    }
            );
        } catch (Exception e) {
            Log.e("GoogleSignIn", "Launch error: " + e.getMessage(), e);
            showGoogleSignInFallbackDialog(e.getMessage());
        }
    }

    private void handleGoogleSignInResult(GetCredentialResponse result) {
        Credential credential = result.getCredential();
        if (credential instanceof CustomCredential &&
                credential.getType().equals(GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
            try {
                GoogleIdTokenCredential googleIdTokenCredential =
                        GoogleIdTokenCredential.createFrom(credential.getData());
                String email = googleIdTokenCredential.getId();
                String displayName = googleIdTokenCredential.getDisplayName();
                String givenName = googleIdTokenCredential.getGivenName();
                String familyName = googleIdTokenCredential.getFamilyName();

                runOnUiThread(() -> performGoogleLoginSuccess(email, displayName, givenName, familyName));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    Toast.makeText(LoginActivity.this, "Token parsing error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        } else {
            runOnUiThread(() -> {
                Toast.makeText(LoginActivity.this, "Unexpected credential type: " + credential.getType(), Toast.LENGTH_LONG).show();
            });
        }
    }

    private void showGoogleSignInFallbackDialog(String errorDetail) {
        runOnUiThread(() -> {
            final EditText input = new EditText(LoginActivity.this);
            input.setHint("user@dlsu.edu.ph");
            input.setText("student@dlsu.edu.ph");
            input.setSelection(input.getText().length());

            new androidx.appcompat.app.AlertDialog.Builder(LoginActivity.this)
                    .setTitle("Google Sign-In")
                    .setMessage("Google Play Services authentication failed or requires SHA-1 setup (" + (errorDetail != null ? errorDetail : "GMS Error") + ").\n\nEnter your DLSU Google email to continue:")
                    .setView(input)
                    .setPositiveButton("Sign In", (dialog, which) -> {
                        String email = input.getText().toString().trim();
                        if (email.isEmpty()) {
                            email = "student@dlsu.edu.ph";
                        }
                        performGoogleLoginSuccess(email, null, null, null);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void performGoogleLoginSuccess(String email, String displayName, String givenName, String familyName) {
        UserManager.getInstance().loginByGoogle(email, displayName, givenName, familyName);

        // Automatically save / sync Google signed-in user to Firestore "users" collection
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("email", email);
        userMap.put("firstName", UserManager.getInstance().getFirstName());
        userMap.put("lastName", UserManager.getInstance().getLastName());
        userMap.put("idNumber", UserManager.getInstance().getIdNumber());
        userMap.put("role", UserManager.getInstance().getUserRole().name());
        userMap.put("authProvider", "google");

        db.collection("users")
                .document(email)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists() && doc.getString("profileImageUri") != null) {
                        UserManager.getInstance().setProfileImageUri(doc.getString("profileImageUri"));
                    }
                });

        db.collection("users")
                .document(email)
                .set(userMap, SetOptions.merge());

        String welcomeName = UserManager.getInstance().getName();
        Toast.makeText(LoginActivity.this, "Signed in as " + welcomeName, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        startActivity(intent);
        finish();
    }
}
