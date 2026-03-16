package com.example.birdy;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    // Admin credentials
    private final String ADMIN_EMAIL = "admin@gmail.com";
    private final String ADMIN_PASSWORD = "1234";

    // User credentials
    private final String USER_EMAIL = "user@gmail.com";
    private final String USER_PASSWORD = "1234";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Handle system bars padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Find UI elements
        EditText emailInput = findViewById(R.id.email_input);
        EditText passwordInput = findViewById(R.id.password_input);
        Button loginButton = findViewById(R.id.login_button);
        TextView errorText = findViewById(R.id.error_text);

        // Login button click listener
        loginButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();

            Intent intent = null;

            if(email.equals(ADMIN_EMAIL) && password.equals(ADMIN_PASSWORD)) {
                // Admin goes to CameraActivity
                intent = new Intent(MainActivity.this, CameraActivity.class);
            } else if(email.equals(USER_EMAIL) && password.equals(USER_PASSWORD)) {
                // User goes to DashboardActivity
                intent = new Intent(MainActivity.this, DashboardActivity.class);
            }

            if(intent != null) {
                // Login successful
                Toast.makeText(this, "Login Successful ✅", Toast.LENGTH_SHORT).show();
                errorText.setVisibility(View.GONE);
                startActivity(intent);
                finish(); // optional: prevent back to login
            } else {
                // Login failed
                errorText.setVisibility(View.VISIBLE);
                Toast.makeText(this, "Invalid email or password ❌", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
