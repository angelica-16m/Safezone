from flask import Flask, request, jsonify
from flask_cors import CORS
import json
import os
from datetime import datetime
import math

app = Flask(__name__)
CORS(app)

# Simple file storage
DATA_FILE = 'data.json'

# Load data from file
def load_data():
    if os.path.exists(DATA_FILE):
        with open(DATA_FILE, 'r') as f:
            return json.load(f)
    return {'users': {}, 'locations': {}, 'alerts': {}}

# Save data to file
def save_data(data):
    with open(DATA_FILE, 'w') as f:
        json.dump(data, f, indent=2)

# Calculate distance between two points (in km)
def calculate_distance(lat1, lon1, lat2, lon2):
    R = 6371  # Earth radius in km
    lat1, lon1, lat2, lon2 = map(math.radians, [lat1, lon1, lat2, lon2])
    dlat = lat2 - lat1
    dlon = lon2 - lon1
    a = math.sin(dlat/2)**2 + math.cos(lat1) * math.cos(lat2) * math.sin(dlon/2)**2
    c = 2 * math.asin(math.sqrt(a))
    return R * c

# Register new user
@app.route('/register', methods=['POST'])
def register():
    data = request.json
    email = data.get('email')
    password = data.get('password')
    name = data.get('name')
    contacts = data.get('contacts', [])
    
    db = load_data()
    
    # Check if user exists
    if email in db['users']:
        return jsonify({'success': False, 'message': 'User already exists'}), 400
    
    # Create user
    db['users'][email] = {
        'password': password,
        'name': name,
        'contacts': contacts
    }
    save_data(db)
    
    return jsonify({'success': True, 'name': name, 'email': email})

# Login user
@app.route('/login', methods=['POST'])
def login():
    data = request.json
    email = data.get('email')
    password = data.get('password')
    
    db = load_data()
    
    if email not in db['users']:
        return jsonify({'success': False, 'message': 'User not found'}), 404
    
    if db['users'][email]['password'] != password:
        return jsonify({'success': False, 'message': 'Wrong password'}), 401
    
    return jsonify({
        'success': True,
        'name': db['users'][email]['name'],
        'email': email
    })

# Update user location
@app.route('/update-location', methods=['POST'])
def update_location():
    data = request.json
    email = data.get('email')
    latitude = data.get('latitude')
    longitude = data.get('longitude')
    
    db = load_data()
    db['locations'][email] = {
        'latitude': latitude,
        'longitude': longitude,
        'time': datetime.now().isoformat()
    }
    save_data(db)
    
    return jsonify({'success': True})

# Send panic alert
@app.route('/panic', methods=['POST'])
def panic():
    data = request.json
    email = data.get('email')
    latitude = data.get('latitude')
    longitude = data.get('longitude')
    emergency_type = data.get('emergencyType', 'general')
    
    db = load_data()
    
    # Create alert
    alert_id = f"alert_{len(db['alerts'])}_{int(datetime.now().timestamp())}"
    db['alerts'][alert_id] = {
        'email': email,
        'latitude': latitude,
        'longitude': longitude,
        'emergencyType': emergency_type,
        'status': 'active',
        'time': datetime.now().isoformat()
    }
    
    # Count nearby users
    nearby_count = 0
    for user_email, loc in db['locations'].items():
        if user_email != email:
            dist = calculate_distance(latitude, longitude, loc['latitude'], loc['longitude'])
            if dist <= 5:  # 5km radius
                nearby_count += 1
    
    save_data(db)
    
    return jsonify({
        'success': True,
        'alertId': alert_id,
        'notifiedUsers': nearby_count
    })

# Get user contacts
@app.route('/contacts/<email>', methods=['GET'])
def get_contacts(email):
    db = load_data()
    
    if email not in db['users']:
        return jsonify({'contacts': []})
    
    contacts = db['users'][email].get('contacts', [])
    return jsonify({'contacts': contacts})

# Save user contacts
@app.route('/contacts', methods=['POST'])
def save_contacts():
    data = request.json
    email = data.get('email')
    contacts = data.get('contacts', [])
    
    db = load_data()
    
    if email in db['users']:
        db['users'][email]['contacts'] = contacts
        save_data(db)
        return jsonify({'success': True})
    
    return jsonify({'success': False, 'message': 'User not found'}), 404

# Get active alerts
@app.route('/active-alerts', methods=['GET'])
def active_alerts():
    db = load_data()
    alerts = [alert for alert in db['alerts'].values() if alert['status'] == 'active']
    return jsonify({'alerts': alerts})

if __name__ == '__main__':
    print("=" * 50)
    print("SafeZone Server Running!")
    print("=" * 50)
    print("Server URL: http://0.0.0.0:5000")
    print("Make sure to update the IP in ApiService.java")
    print("=" * 50)
    app.run(host='0.0.0.0', port=5000, debug=True)
