package com.safezone.app;

import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Simple API service to communicate with Python backend
 * Handles all HTTP requests (GET, POST)
 */
public class ApiService {
    
    // IMPORTANT: Change this to your computer's IP address
    private static final String BASE_URL = "http://192.168.1.100:5000";
    
    /**
     * Register new user
     */
    public static JSONObject register(String email, String password, String name, JSONArray contacts) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("password", password);
            json.put("name", name);
            json.put("contacts", contacts);
            
            return sendPostRequest("/register", json);
        } catch (Exception e) {
            Log.e("API", "Register error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Login user
     */
    public static JSONObject login(String email, String password) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("password", password);
            
            return sendPostRequest("/login", json);
        } catch (Exception e) {
            Log.e("API", "Login error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Update user location
     */
    public static JSONObject updateLocation(String email, double latitude, double longitude) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("latitude", latitude);
            json.put("longitude", longitude);
            
            return sendPostRequest("/update-location", json);
        } catch (Exception e) {
            Log.e("API", "Location update error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Send panic alert
     */
    public static JSONObject sendPanic(String email, double latitude, double longitude, String emergencyType) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("latitude", latitude);
            json.put("longitude", longitude);
            json.put("emergencyType", emergencyType);
            
            return sendPostRequest("/panic", json);
        } catch (Exception e) {
            Log.e("API", "Panic error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Get user contacts
     */
    public static JSONObject getContacts(String email) {
        try {
            return sendGetRequest("/contacts/" + email);
        } catch (Exception e) {
            Log.e("API", "Get contacts error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Save user contacts
     */
    public static JSONObject saveContacts(String email, JSONArray contacts) {
        try {
            JSONObject json = new JSONObject();
            json.put("email", email);
            json.put("contacts", contacts);
            
            return sendPostRequest("/contacts", json);
        } catch (Exception e) {
            Log.e("API", "Save contacts error: " + e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }
    
    /**
     * Send POST request to server
     */
    private static JSONObject sendPostRequest(String endpoint, JSONObject data) throws Exception {
        URL url = new URL(BASE_URL + endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        
        // Send data
        OutputStream os = conn.getOutputStream();
        os.write(data.toString().getBytes());
        os.close();
        
        // Read response
        return readResponse(conn);
    }
    
    /**
     * Send GET request to server
     */
    private static JSONObject sendGetRequest(String endpoint) throws Exception {
        URL url = new URL(BASE_URL + endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        
        return readResponse(conn);
    }
    
    /**
     * Read HTTP response
     */
    private static JSONObject readResponse(HttpURLConnection conn) throws Exception {
        int responseCode = conn.getResponseCode();
        
        InputStream is;
        if (responseCode >= 200 && responseCode < 300) {
            is = conn.getInputStream();
        } else {
            is = conn.getErrorStream();
        }
        
        BufferedReader br = new BufferedReader(new InputStreamReader(is));
        StringBuilder response = new StringBuilder();
        String line;
        
        while ((line = br.readLine()) != null) {
            response.append(line);
        }
        br.close();
        
        return new JSONObject(response.toString());
    }
    
    /**
     * Create error response
     */
    private static JSONObject createErrorResponse(String message) {
        try {
            JSONObject error = new JSONObject();
            error.put("success", false);
            error.put("message", message);
            return error;
        } catch (Exception e) {
            return new JSONObject();
        }
    }
}
