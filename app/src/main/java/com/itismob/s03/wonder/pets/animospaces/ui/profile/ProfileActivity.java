package com.itismob.s03.wonder.pets.animospaces.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.UserManager;
import com.itismob.s03.wonder.pets.animospaces.model.UserRole;
import com.itismob.s03.wonder.pets.animospaces.ui.auth.LoginActivity;
import com.itismob.s03.wonder.pets.animospaces.util.BottomNavHelper;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvProfileRole;
    private View layoutPersonNameContainer;
    private View layoutOrgNameContainer;
    private EditText etFirstName;
    private EditText etLastName;
    private EditText etOrgName;
    private EditText etEmail;
    private EditText etId;
    private ImageView ivProfileAvatar;
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        View rootLayout = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ImageButton btnBack = findViewById(R.id.btn_profile_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        tvProfileRole = findViewById(R.id.tv_profile_role);
        layoutPersonNameContainer = findViewById(R.id.layout_person_name_container);
        layoutOrgNameContainer = findViewById(R.id.layout_org_name_container);
        etFirstName = findViewById(R.id.et_profile_first_name);
        etLastName = findViewById(R.id.et_profile_last_name);
        etOrgName = findViewById(R.id.et_profile_org_name);
        etEmail = findViewById(R.id.et_profile_email);
        etId = findViewById(R.id.et_profile_id);
        ivProfileAvatar = findViewById(R.id.iv_profile_avatar);
        MaterialButton btnSaveProfile = findViewById(R.id.btn_save_profile);

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) {
                            uploadProfileImageToFirebaseStorage(imageUri);
                        }
                    }
                }
        );

        View avatarContainer = findViewById(R.id.layout_avatar_container);
        if (avatarContainer != null) {
            avatarContainer.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                imagePickerLauncher.launch(intent);
            });
        }

        if (btnSaveProfile != null) {
            btnSaveProfile.setOnClickListener(v -> {
                UserManager user = UserManager.getInstance();
                UserRole role = user.getUserRole();
                String email = etEmail != null && etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
                String id = etId != null && etId.getText() != null ? etId.getText().toString().trim() : "";

                if (role == UserRole.STUDENT_ORGANIZATION) {
                    String orgName = etOrgName != null && etOrgName.getText() != null ? etOrgName.getText().toString().trim() : "";
                    if (orgName.isEmpty() || email.isEmpty() || id.isEmpty()) {
                        Toast.makeText(this, "Please fill in all organization details.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    user.setSession(orgName, "", id, email, role);
                } else {
                    String firstName = etFirstName != null && etFirstName.getText() != null ? etFirstName.getText().toString().trim() : "";
                    String lastName = etLastName != null && etLastName.getText() != null ? etLastName.getText().toString().trim() : "";

                    if (firstName.isEmpty() || email.isEmpty() || id.isEmpty()) {
                        Toast.makeText(this, "Please fill in all profile details.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    user.setSession(firstName, lastName, id, email, role);
                }

                // Sync text profile data to Firestore (without image upload/cloud costs)
                syncProfileDataToFirestore(email, user.getFirstName(), user.getLastName(), id, role != null ? role.name() : "REGULAR_STUDENT", user.getProfileImageUri());

                Toast.makeText(this, "Profile changes saved successfully!", Toast.LENGTH_SHORT).show();
                finish();
            });
        }

        updateProfileDisplay();

        TextView tvLogout = findViewById(R.id.tv_logout);
        if (tvLogout != null) {
            tvLogout.setOnClickListener(v -> {
                Toast.makeText(ProfileActivity.this, "Logged out successfully.", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }

        BottomNavHelper.setupBottomNav(this, 3); // Highlight Profile Tab (Index 3)
    }

    private void uploadProfileImageToFirebaseStorage(Uri imageUri) {
        String userEmail = UserManager.getInstance().getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            userEmail = "user_" + System.currentTimeMillis();
        }
        final String finalEmail = userEmail;
        String storagePath = "profile_images/" + finalEmail.replace(".", "_") + ".jpg";

        StorageReference storageRef =
                FirebaseStorage.getInstance().getReference().child(storagePath);

        Toast.makeText(this, "Uploading profile picture to cloud storage...", Toast.LENGTH_SHORT).show();

        storageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    String downloadUrl = downloadUri.toString();
                    UserManager.getInstance().setProfileImageUri(downloadUrl);

                    if (ivProfileAvatar != null) {
                        Glide.with(this)
                                .load(downloadUrl)
                                .placeholder(R.drawable.ic_user_avatar)
                                .error(R.drawable.ic_user_avatar)
                                .into(ivProfileAvatar);
                    }

                    syncProfileDataToFirestore(finalEmail, UserManager.getInstance().getFirstName(), UserManager.getInstance().getLastName(), UserManager.getInstance().getIdNumber(), UserManager.getInstance().getUserRole() != null ? UserManager.getInstance().getUserRole().name() : "REGULAR_STUDENT", downloadUrl);

                    Toast.makeText(this, "Profile picture uploaded to cloud storage successfully!", Toast.LENGTH_SHORT).show();
                }))
                .addOnFailureListener(e -> Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void syncProfileDataToFirestore(String email, String firstName, String lastName, String idNumber, String role, String profileImageUri) {
        if (email == null || email.isEmpty()) return;
        Map<String, Object> map = new HashMap<>();
        map.put("firstName", firstName);
        map.put("lastName", lastName);
        map.put("email", email);
        map.put("idNumber", idNumber);
        map.put("role", role);
        if (profileImageUri != null && !profileImageUri.isEmpty()) {
            map.put("profileImageUri", profileImageUri);
        }

        FirebaseFirestore.getInstance().collection("users")
                .document(email)
                .set(map, SetOptions.merge());
    }

    private void syncProfileDataToFirestore(String email, String firstName, String lastName, String idNumber, String role) {
        syncProfileDataToFirestore(email, firstName, lastName, idNumber, role, UserManager.getInstance().getProfileImageUri());
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setupBottomNav(this, 3);
        updateProfileDisplay();
    }

    private void updateProfileDisplay() {
        UserManager user = UserManager.getInstance();
        UserRole role = user.getUserRole();

        if (role == UserRole.STUDENT_ORGANIZATION) {
            if (layoutOrgNameContainer != null) layoutOrgNameContainer.setVisibility(View.VISIBLE);
            if (layoutPersonNameContainer != null) layoutPersonNameContainer.setVisibility(View.GONE);
            if (etOrgName != null && !etOrgName.hasFocus()) {
                etOrgName.setText(user.getName());
            }
        } else {
            if (layoutOrgNameContainer != null) layoutOrgNameContainer.setVisibility(View.GONE);
            if (layoutPersonNameContainer != null) layoutPersonNameContainer.setVisibility(View.VISIBLE);
            if (etFirstName != null && !etFirstName.hasFocus()) etFirstName.setText(user.getFirstName());
            if (etLastName != null && !etLastName.hasFocus()) etLastName.setText(user.getLastName());
        }

        if (etEmail != null && !etEmail.hasFocus()) etEmail.setText(user.getEmail());
        if (etId != null && !etId.hasFocus()) etId.setText(user.getIdNumber());

        if (tvProfileRole != null) {
            tvProfileRole.setText(role != null ? role.getDisplayName() : "Regular Student");
        }

        if (ivProfileAvatar != null) {
            String uriStr = user.getProfileImageUri();
            if (uriStr != null && !uriStr.isEmpty()) {
                Glide.with(this)
                        .load(Uri.parse(uriStr))
                        .placeholder(R.drawable.ic_user_avatar)
                        .error(R.drawable.ic_user_avatar)
                        .into(ivProfileAvatar);
            } else {
                ivProfileAvatar.setImageResource(R.drawable.ic_user_avatar);
            }
        }
    }
}
