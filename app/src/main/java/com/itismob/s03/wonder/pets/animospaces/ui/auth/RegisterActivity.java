package com.itismob.s03.wonder.pets.animospaces.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s03.wonder.pets.animospaces.R;
import com.itismob.s03.wonder.pets.animospaces.data.UserManager;
import com.itismob.s03.wonder.pets.animospaces.model.UserRole;
import com.itismob.s03.wonder.pets.animospaces.ui.home.HomeActivity;
import com.itismob.s03.wonder.pets.animospaces.util.PasswordUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private Spinner spinnerRegRole;
    private final UserRole[] registerRoles = {
            UserRole.REGULAR_STUDENT,
            UserRole.STUDENT_ORGANIZATION,
            UserRole.FACULTY,
            UserRole.ADMIN
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        View rootLayout = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spinnerRegRole = findViewById(R.id.spinner_reg_role);
        setupRoleSpinner();

        EditText etFirstName = findViewById(R.id.et_reg_first_name);
        EditText etLastName = findViewById(R.id.et_reg_last_name);
        EditText etIdNumber = findViewById(R.id.et_reg_id_number);
        EditText etEmail = findViewById(R.id.et_reg_email);
        EditText etPassword = findViewById(R.id.et_reg_password);
        EditText etConfirmPassword = findViewById(R.id.et_reg_confirm_password);
        MaterialButton btnRegister = findViewById(R.id.btn_register);
        TextView tvGotoLogin = findViewById(R.id.tv_goto_login);

        btnRegister.setOnClickListener(v -> {
            String firstName = etFirstName.getText().toString().trim();
            String lastName = etLastName.getText().toString().trim();
            String idNumber = etIdNumber.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();

            if (firstName.isEmpty() || lastName.isEmpty() || idNumber.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all registration fields.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.endsWith("@dlsu.edu.ph")) {
                Toast.makeText(this, "Registration requires a valid DLSU institutional email (@dlsu.edu.ph).", Toast.LENGTH_LONG).show();
                return;
            }

            if (!password.equals(confirmPassword)) {
                Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show();
                return;
            }

            int selectedRoleIndex = spinnerRegRole.getSelectedItemPosition();
            UserRole selectedRole = registerRoles[selectedRoleIndex];

            // Save user to Firestore "users" collection
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("email", email);
            userMap.put("idNumber", idNumber);
            userMap.put("firstName", firstName);
            userMap.put("lastName", lastName);
            userMap.put("password", PasswordUtils.hashPassword(password));
            userMap.put("role", selectedRole.name());
            userMap.put("profileImageUri", "");

            db.collection("users")
                    .document(email)
                    .set(userMap)
                    .addOnSuccessListener(aVoid -> {
                        UserManager.getInstance().setSession(firstName, lastName, idNumber, email, selectedRole);
                        Toast.makeText(this, "Account registered successfully as " + selectedRole.getDisplayName() + "!", Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
                        startActivity(intent);
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Registration failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });

        if (tvGotoLogin != null) {
            tvGotoLogin.setOnClickListener(v -> finish());
        }
    }

    private void setupRoleSpinner() {
        List<String> options = new ArrayList<>();
        options.add("Regular Student");
        options.add("Student Organization");
        options.add("Faculty Member");
        options.add("Administrator");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRegRole.setAdapter(adapter);
    }
}
