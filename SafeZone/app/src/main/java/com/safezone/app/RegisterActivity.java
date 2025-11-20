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
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Registration screen - Create new account
 */
public class RegisterActivity extends AppCompatActivity {
    
    private EditText nameInput, emailInput, passwordInput;
    private EditText contact1Name, contact1Phone, contact2Name, contact2Phone;
    private Button registerButton;
    private TextView loginLink;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        
        // Get UI elements
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        contact1Name = findViewById(R.id.contact1Name);
        contact1Phone = findViewById(R.id.contact1Phone);
        contact2Name = findViewById(R.id.contact2Name);
        contact2Phone = findViewById(R.id.contact2Phone);
        registerButton = findViewById(R.id.registerButton);
        loginLink = findViewById(R.id.loginLink);
        
        // Register button click
        registerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                register();
            }
        });
        
        // Login link click
        loginLink.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
    
    /**
     * Register new user
     */
    private void register() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();
        
        // Validate input
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Build contacts array
        JSONArray contacts = new JSONArray();
        try {
            String c1Name = contact1Name.getText().toString().trim();
            String c1Phone = contact1Phone.getText().toString().trim();
            if (!c1Name.isEmpty() && !c1Phone.isEmpty()) {
                JSONObject contact1 = new JSONObject();
                contact1.put("name", c1Name);
                contact1.put("phone", c1Phone);
                contacts.put(contact1);
            }
            
            String c2Name = contact2Name.getText().toString().trim();
            String c2Phone = contact2Phone.getText().toString().trim();
            if (!c2Name.isEmpty() && !c2Phone.isEmpty()) {
                JSONObject contact2 = new JSONObject();
                contact2.put("name", c2Name);
                contact2.put("phone", c2Phone);
                contacts.put(contact2);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Show loading
        registerButton.setEnabled(false);
        registerButton.setText("Creating account...");
        
        // Call API in background thread
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = ApiService.register(email, password, name, contacts);
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (response.getBoolean("success")) {
                                    // Save login info
                                    SharedPreferences prefs = getSharedPreferences("SafeZone", MODE_PRIVATE);
                                    prefs.edit()
                                        .putString("email", email)
                                        .putString("name", name)
                                        .apply();
                                    
                                    Toast.makeText(RegisterActivity.this, "Account created!", Toast.LENGTH_SHORT).show();
                                    goToMain();
                                } else {
                                    Toast.makeText(RegisterActivity.this, response.getString("message"), Toast.LENGTH_SHORT).show();
                                    registerButton.setEnabled(true);
                                    registerButton.setText("Register");
                                }
                            } catch (Exception e) {
                                Toast.makeText(RegisterActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                registerButton.setEnabled(true);
                                registerButton.setText("Register");
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(RegisterActivity.this, "Connection error. Check server.", Toast.LENGTH_LONG).show();
                            registerButton.setEnabled(true);
                            registerButton.setText("Register");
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
