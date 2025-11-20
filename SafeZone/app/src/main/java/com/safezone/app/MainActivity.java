package com.safezone.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.*;
import org.json.JSONObject;

/**
 * Main dashboard - Panic button and emergency features
 */
public class MainActivity extends AppCompatActivity {
    
    private TextView welcomeText, locationText;
    private Button panicButton, contactsButton, logoutButton, trackingButton;
    private Spinner emergencyTypeSpinner;
    private SharedPreferences prefs;
    private FusedLocationProviderClient locationClient;
    private Location currentLocation;
    private boolean isTracking = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // Get shared preferences
        prefs = getSharedPreferences("SafeZone", MODE_PRIVATE);
        String name = prefs.getString("name", "User");
        
        // Get UI elements
        welcomeText = findViewById(R.id.welcomeText);
        locationText = findViewById(R.id.locationText);
        panicButton = findViewById(R.id.panicButton);
        contactsButton = findViewById(R.id.contactsButton);
        logoutButton = findViewById(R.id.logoutButton);
        trackingButton = findViewById(R.id.trackingButton);
        emergencyTypeSpinner = findViewById(R.id.emergencyTypeSpinner);
        
        welcomeText.setText("Hello, " + name);
        
        // Setup emergency types
        String[] emergencyTypes = {
            "General Emergency", "Harassment", "Robbery", "Assault",
            "Medical Emergency", "Fire", "Accident", "Stalking",
            "Domestic Violence", "Kidnapping"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, 
            android.R.layout.simple_spinner_item, emergencyTypes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        emergencyTypeSpinner.setAdapter(adapter);
        
        // Setup location client
        locationClient = LocationServices.getFusedLocationProviderClient(this);
        
        // Panic button click (hold for 2 seconds)
        panicButton.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                sendPanicAlert();
                return true;
            }
        });
        
        // Tracking button
        trackingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isTracking) {
                    stopTracking();
                } else {
                    startTracking();
                }
            }
        });
        
        // Contacts button
        contactsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ContactsActivity.class);
                startActivity(intent);
            }
        });
        
        // Logout button
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().clear().apply();
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }
    
    /**
     * Start location tracking
     */
    private void startTracking() {
        // Check permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, 
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }
        
        isTracking = true;
        trackingButton.setText("Stop Tracking");
        trackingButton.setBackgroundColor(getColor(android.R.color.holo_red_dark));
        
        // Get location updates
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setInterval(10000); // 10 seconds
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        
        locationClient.requestLocationUpdates(locationRequest, locationCallback, null);
        
        Toast.makeText(this, "Location tracking started", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Stop location tracking
     */
    private void stopTracking() {
        isTracking = false;
        trackingButton.setText("Start Tracking");
        trackingButton.setBackgroundColor(getColor(android.R.color.holo_green_dark));
        locationClient.removeLocationUpdates(locationCallback);
        locationText.setText("Location: Not tracking");
        Toast.makeText(this, "Location tracking stopped", Toast.LENGTH_SHORT).show();
    }
    
    /**
     * Location callback
     */
    private LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult locationResult) {
            if (locationResult == null) return;
            
            currentLocation = locationResult.getLastLocation();
            double lat = currentLocation.getLatitude();
            double lon = currentLocation.getLongitude();
            
            locationText.setText(String.format("Location: %.4f, %.4f", lat, lon));
            
            // Update location on server
            String email = prefs.getString("email", "");
            new Thread(new Runnable() {
                @Override
                public void run() {
                    ApiService.updateLocation(email, lat, lon);
                }
            }).start();
        }
    };
    
    /**
     * Send panic alert
     */
    private void sendPanicAlert() {
        if (currentLocation == null) {
            Toast.makeText(this, "Please start location tracking first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Vibrate phone
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        vibrator.vibrate(500);
        
        panicButton.setEnabled(false);
        panicButton.setText("SENDING ALERT...");
        
        String email = prefs.getString("email", "");
        double lat = currentLocation.getLatitude();
        double lon = currentLocation.getLongitude();
        String emergencyType = emergencyTypeSpinner.getSelectedItem().toString();
        
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = ApiService.sendPanic(email, lat, lon, emergencyType);
                    
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (response.getBoolean("success")) {
                                    int notified = response.getInt("notifiedUsers");
                                    Toast.makeText(MainActivity.this, 
                                        "🚨 EMERGENCY ALERT SENT!\n" + notified + " nearby users notified", 
                                        Toast.LENGTH_LONG).show();
                                    
                                    panicButton.setText("ALERT ACTIVE");
                                    panicButton.setBackgroundColor(getColor(android.R.color.holo_red_dark));
                                } else {
                                    Toast.makeText(MainActivity.this, "Failed to send alert", Toast.LENGTH_SHORT).show();
                                    panicButton.setEnabled(true);
                                    panicButton.setText("HOLD FOR 2 SECONDS\nPANIC BUTTON");
                                }
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                panicButton.setEnabled(true);
                                panicButton.setText("HOLD FOR 2 SECONDS\nPANIC BUTTON");
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this, "Connection error", Toast.LENGTH_SHORT).show();
                            panicButton.setEnabled(true);
                            panicButton.setText("HOLD FOR 2 SECONDS\nPANIC BUTTON");
                        }
                    });
                }
            }
        }).start();
    }
}
