from flask import Flask, request, jsonify
import sqlite3
import pickle
import numpy as np
from sklearn.ensemble import IsolationForest

app = Flask(__name__)

# --- One-time model training ---
def train_model():
    X_train = np.array([
        [0.01, 60, 1.0],
        [0.02, 65, 1.1],
        [0.03, 70, 1.2],
        [0.04, 75, 1.3],
        [0.05, 80, 1.4],
        [0.06, 85, 1.5],
    ])
    model = IsolationForest(contamination=0.2, random_state=42)
    model.fit(X_train)
    pickle.dump(model, open("fault_model.pkl", "wb"))

try:
    model = pickle.load(open("fault_model.pkl", "rb"))
except:
    train_model()
    model = pickle.load(open("fault_model.pkl", "rb"))

# --- Database Setup ---
import os

def init_database():
    try:
        # Create database directory if it doesn't exist
        db_path = 'fault_data.db'
        
        # Remove existing database to recreate with correct schema
        if os.path.exists(db_path):
            os.remove(db_path)
            print("Removed existing database to update schema")
        
        # Initialize database and create table
        conn = sqlite3.connect(db_path)
        conn.execute('''CREATE TABLE IF NOT EXISTS FaultLog
                 (id INTEGER PRIMARY KEY AUTOINCREMENT,
                  vibration REAL,
                  temperature REAL,
                  pressure REAL,
                  status TEXT,
                  timestamp DATETIME DEFAULT CURRENT_TIMESTAMP)''')
        conn.commit()
        conn.close()
        print("✅ Database initialized successfully!")
    except Exception as e:
        print(f"❌ Database initialization error: {str(e)}")
        raise

# Initialize database on startup
init_database()

# --- MODULE 1: Data Reception ---
@app.route('/data', methods=['POST'])
def receive_data():
    data = request.get_json()
    print("📩 Data received from Java:", data)
    return jsonify({"message": "Data received successfully!", "data": data})

# --- MODULE 2: AI Fault Detection + SQL Logging ---
@app.route('/predict', methods=['POST'])
def predict_fault():
    try:
        data = request.get_json()
        print("\n=== Fault Detection Debug ===")
        print("📩 Data received from Java:", data)
        
        v = float(data.get("vibration", 0))
        t = float(data.get("temperature", 0))
        p = float(data.get("pressure", 0))
        
        print(f"Parsed values - Vibration: {v}, Temperature: {t}, Pressure: {p}")
        print(f"Normal ranges - Vibration: [0.01-0.06], Temperature: [60-85], Pressure: [1.0-1.5]")

        # Check if values are within normal ranges
        is_vibration_normal = 0.01 <= v <= 0.06
        is_temperature_normal = 60 <= t <= 85
        is_pressure_normal = 1.0 <= p <= 1.5

        if is_vibration_normal and is_temperature_normal and is_pressure_normal:
            result = "NORMAL ✅"
            print("✅ Values within normal range")
        else:
            result = "FAULT DETECTED 🚨"
            reasons = []
            if not is_vibration_normal:
                reasons.append(f"Vibration {v} outside range [0.01-0.06]")
            if not is_temperature_normal:
                reasons.append(f"Temperature {t} outside range [60-85]")
            if not is_pressure_normal:
                reasons.append(f"Pressure {p} outside range [1.0-1.5]")
            print("⚠️ Fault detected:", ", ".join(reasons))

        # Save to database
        try:
            conn = sqlite3.connect('fault_data.db')
            conn.execute("INSERT INTO FaultLog (vibration, temperature, pressure, status) VALUES (?, ?, ?, ?)",
                      (v, t, p, result))
            conn.commit()
            conn.close()
            print("✅ Data saved to database")
        except Exception as db_error:
            print(f"❌ Database error: {str(db_error)}")
            return jsonify({"error": "Database error", "message": str(db_error)}), 500

        return jsonify({
            "vibration": str(v),
            "temperature": str(t),
            "pressure": str(p),
            "status": result
        })
    except Exception as e:
        print(f"❌ Processing error: {str(e)}")
        return jsonify({"error": "Processing error", "message": str(e)}), 500

    print(f"🧠 Final prediction → {result}")
    response_data = {
        "vibration": str(v),
        "temperature": str(t),
        "pressure": str(p),
        "status": result
    }
    return jsonify(response_data)

# --- MODULE 3: Database Access ---
@app.route('/getdata', methods=['GET'])
def get_data():
    try:
        conn = sqlite3.connect('fault_data.db')
        # Get column information
        cursor = conn.execute("PRAGMA table_info(FaultLog)")
        columns = [column[1] for column in cursor.fetchall()]
        
        # Adjust query based on available columns
        if 'timestamp' in columns:
            query = """
                SELECT vibration, temperature, pressure, status 
                FROM FaultLog 
                ORDER BY timestamp DESC 
                LIMIT 100
            """
        else:
            query = """
                SELECT vibration, temperature, pressure, status 
                FROM FaultLog 
                ORDER BY id DESC 
                LIMIT 100
            """
            
        cursor = conn.execute(query)
        records = []
        for row in cursor:
            records.append({
                "vibration": str(row[0]),
                "temperature": str(row[1]),
                "pressure": str(row[2]),
                "status": str(row[3])
            })
        conn.close()
        print(f"📊 Retrieved {len(records)} records from database")
        return jsonify(records)
    except Exception as e:
        print(f"❌ Database error in get_data: {str(e)}")
        return jsonify({"error": "Database error", "message": str(e)}), 500

if __name__ == '__main__':
    app.run(debug=True)
