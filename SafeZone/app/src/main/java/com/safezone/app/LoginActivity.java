package com.safezone.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;

/**
 * Login screen - First screen users see
 */
public class LoginActivity extends AppCompatActivity {
    
    private EditText emailInput, passwordInput;
    private Button loginButton;
    private TextView registerLink;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Get UI elements
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        registerLink = findViewById(R.id.registerLink);
        
        // Check if already logged in
        SharedPreferences prefs = getSharedPreferences("SafeZone", MODE_PRIVATE);
        String savedEmail = prefs.getString("email", null);
        if (savedEmail != null) {
            goToMain();
            return;
        }
        
        // Login button click
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                login();
            }
        });
        
        // Register link click
        registerLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });
    }
    
    /**
     * Login user
     */
    private void login() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();
        
        // Validate input
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show loading
        loginButton.setEnabled(false);
        loginButton.setText("Logging in...");
        
        // Call API in background thread
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = ApiService.login(email, password);
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (response.getBoolean("success")) {
                                    // Save login info
                                    SharedPreferences prefs = getSharedPreferences("SafeZone", MODE_PRIVATE);
                                    prefs.edit()
                                        .putString("email", email)
                                        .putString("name", response.getString("name"))
                                        .apply();
                                    
                                    Toast.makeText(LoginActivity.this, "Welcome back!", Toast.LENGTH_SHORT).show();
                                    goToMain();
                                } else {
                                    Toast.makeText(LoginActivity.this, response.getString("message"), Toast.LENGTH_SHORT).show();
                                    loginButton.setEnabled(true);
                                    loginButton.setText("Login");
                                }
                            } catch (Exception e) {
                                Toast.makeText(LoginActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                loginButton.setEnabled(true);
                                loginButton.setText("Login");
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(LoginActivity.this, "Connection error. Check server.", Toast.LENGTH_LONG).show();
                            loginButton.setEnabled(true);
                            loginButton.setText("Login");
                        }
                    });
                }
            }
        }).start();
    }
    
    /**
     * Go to main screen
     */
    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
