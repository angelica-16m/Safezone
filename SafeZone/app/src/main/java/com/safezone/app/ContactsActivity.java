package com.safezone.app;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Emergency contacts management
 */
public class ContactsActivity extends AppCompatActivity {
    
    private EditText contact1Name, contact1Phone, contact2Name, contact2Phone;
    private EditText contact3Name, contact3Phone;
    private Button saveButton, backButton;
    private SharedPreferences prefs;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);
        
        prefs = getSharedPreferences("SafeZone", MODE_PRIVATE);
        
        // Get UI elements
        contact1Name = findViewById(R.id.contact1Name);
        contact1Phone = findViewById(R.id.contact1Phone);
        contact2Name = findViewById(R.id.contact2Name);
        contact2Phone = findViewById(R.id.contact2Phone);
        contact3Name = findViewById(R.id.contact3Name);
        contact3Phone = findViewById(R.id.contact3Phone);
        saveButton = findViewById(R.id.saveButton);
        backButton = findViewById(R.id.backButton);
        
        // Load existing contacts
        loadContacts();
        
        // Save button
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveContacts();
            }
        });
        
        // Back button
        backButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
    
    /**
     * Load contacts from server
     */
    private void loadContacts() {
        String email = prefs.getString("email", "");
        
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = ApiService.getContacts(email);
                    JSONArray contacts = response.getJSONArray("contacts");
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (contacts.length() > 0) {
                                    JSONObject c1 = contacts.getJSONObject(0);
                                    contact1Name.setText(c1.getString("name"));
                                    contact1Phone.setText(c1.getString("phone"));
                                }
                                if (contacts.length() > 1) {
                                    JSONObject c2 = contacts.getJSONObject(1);
                                    contact2Name.setText(c2.getString("name"));
                                    contact2Phone.setText(c2.getString("phone"));
                                }
                                if (contacts.length() > 2) {
                                    JSONObject c3 = contacts.getJSONObject(2);
                                    contact3Name.setText(c3.getString("name"));
                                    contact3Phone.setText(c3.getString("phone"));
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
    
    /**
     * Save contacts to server
     */
    private void saveContacts() {
        JSONArray contacts = new JSONArray();
        
        try {
            // Contact 1
            String c1Name = contact1Name.getText().toString().trim();
            String c1Phone = contact1Phone.getText().toString().trim();
            if (!c1Name.isEmpty() && !c1Phone.isEmpty()) {
                JSONObject contact1 = new JSONObject();
                contact1.put("name", c1Name);
                contact1.put("phone", c1Phone);
                contacts.put(contact1);
            }
            
            // Contact 2
            String c2Name = contact2Name.getText().toString().trim();
            String c2Phone = contact2Phone.getText().toString().trim();
            if (!c2Name.isEmpty() && !c2Phone.isEmpty()) {
                JSONObject contact2 = new JSONObject();
                contact2.put("name", c2Name);
                contact2.put("phone", c2Phone);
                contacts.put(contact2);
            }
            
            // Contact 3
            String c3Name = contact3Name.getText().toString().trim();
            String c3Phone = contact3Phone.getText().toString().trim();
            if (!c3Name.isEmpty() && !c3Phone.isEmpty()) {
                JSONObject contact3 = new JSONObject();
                contact3.put("name", c3Name);
                contact3.put("phone", c3Phone);
                contacts.put(contact3);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        saveButton.setEnabled(false);
        saveButton.setText("Saving...");
        
        String email = prefs.getString("email", "");
        
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = ApiService.saveContacts(email, contacts);
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (response.getBoolean("success")) {
                                    Toast.makeText(ContactsActivity.this, "Contacts saved!", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(ContactsActivity.this, "Failed to save", Toast.LENGTH_SHORT).show();
                                }
                            } catch (Exception e) {
                                Toast.makeText(ContactsActivity.this, "Error saving", Toast.LENGTH_SHORT).show();
                            }
                            saveButton.setEnabled(true);
                            saveButton.setText("Save Contacts");
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(ContactsActivity.this, "Connection error", Toast.LENGTH_SHORT).show();
                            saveButton.setEnabled(true);
                            saveButton.setText("Save Contacts");
                        }
                    });
                }
            }
        }).start();
    }
}
