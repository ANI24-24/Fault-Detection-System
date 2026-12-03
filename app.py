"""
AI-Based Fault Detection System — Backend API
===============================================
Flask REST API powering the AI fault detection system.
Provides endpoints for sensor data prediction, database logging, and analytics.

Modules:
    1. /predict   — AI-powered fault detection with Isolation Forest
    2. /getdata   — Retrieve prediction history from SQLite
    3. /stats     — Aggregated analytics (counts, rates)
    4. /health    — System health check endpoint
    5. /delete/<id> — Delete a specific record
    6. /clear     — Clear all prediction history
"""

from flask import Flask, request, jsonify
from flask_cors import CORS
from datetime import datetime
import sqlite3
import pickle
import logging
import os
import numpy as np
from sklearn.ensemble import IsolationForest

# ─── App Configuration ───────────────────────────────────────
app = Flask(__name__)
CORS(app)  # Allow cross-origin requests from JavaFX

# Configure logging instead of raw print statements
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s  %(levelname)-8s  %(message)s",
    datefmt="%Y-%m-%d %H:%M:%S"
)
logger = logging.getLogger(__name__)

DB_PATH = "fault_data.db"
MODEL_PATH = "fault_model.pkl"

# Normal operating ranges (used for rule-based + ML hybrid detection)
RANGES = {
    "vibration":   (0.01, 0.06),
    "temperature": (60.0, 85.0),
    "pressure":    (1.0,  1.5),
}


# ─── MODEL TRAINING ──────────────────────────────────────────
def train_model():
    """Train an Isolation Forest model on synthetic normal operating data."""
    logger.info("Training Isolation Forest model...")

    # Expanded training dataset — realistic normal operating conditions
    np.random.seed(42)
    n_samples = 200
    vibration_samples   = np.random.uniform(0.01, 0.06, n_samples)
    temperature_samples = np.random.uniform(60, 85, n_samples)
    pressure_samples    = np.random.uniform(1.0, 1.5, n_samples)

    X_train = np.column_stack([vibration_samples, temperature_samples, pressure_samples])

    model = IsolationForest(
        n_estimators=100,
        contamination=0.05,
        random_state=42,
        max_samples="auto"
    )
    model.fit(X_train)

    with open(MODEL_PATH, "wb") as f:
        pickle.dump(model, f)
    logger.info("Model trained and saved to %s (%d samples)", MODEL_PATH, n_samples)


def load_model():
    """Load the pre-trained model, training a new one if necessary."""
    try:
        with open(MODEL_PATH, "rb") as f:
            return pickle.load(f)
    except (FileNotFoundError, EOFError, pickle.UnpicklingError):
        logger.warning("Model file not found or corrupted — retraining...")
        train_model()
        with open(MODEL_PATH, "rb") as f:
            return pickle.load(f)


model = load_model()


# ─── DATABASE SETUP ──────────────────────────────────────────
def get_db():
    """Get a database connection with row_factory for dict-like access."""
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def init_database():
    """Create the FaultLog table if it does not exist.
    Migrates existing tables to add new columns safely.
    NOTE: Does NOT delete existing data — safe for production."""
    try:
        with get_db() as conn:
            conn.execute("""
                CREATE TABLE IF NOT EXISTS FaultLog (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    vibration   REAL    NOT NULL,
                    temperature REAL    NOT NULL,
                    pressure    REAL    NOT NULL,
                    status      TEXT    NOT NULL,
                    confidence  REAL    DEFAULT 0.0,
                    timestamp   DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """)
            # Migrate: add 'confidence' column if missing from older schema
            cursor = conn.execute("PRAGMA table_info(FaultLog)")
            columns = [col[1] for col in cursor.fetchall()]
            if "confidence" not in columns:
                conn.execute("ALTER TABLE FaultLog ADD COLUMN confidence REAL DEFAULT 0.0")
                logger.info("Migrated database: added 'confidence' column")
            conn.commit()
        logger.info("Database initialized successfully (%s)", DB_PATH)
    except Exception as e:
        logger.error("Database initialization failed: %s", e)
        raise


init_database()


# ─── HELPER: Validate sensor input ──────────────────────────
def validate_sensor_data(data):
    """Validate and extract sensor values from request JSON.
    Returns (vibration, temperature, pressure) or raises ValueError."""
    if not data:
        raise ValueError("No JSON payload received")

    try:
        v = float(data.get("vibration", 0))
        t = float(data.get("temperature", 0))
        p = float(data.get("pressure", 0))
    except (TypeError, ValueError):
        raise ValueError("Sensor values must be valid numbers")

    errors = []
    lo, hi = RANGES["vibration"]
    if not (lo <= v <= hi):
        errors.append(f"Vibration {v} outside range [{lo}-{hi}]")
    lo, hi = RANGES["temperature"]
    if not (lo <= t <= hi):
        errors.append(f"Temperature {t} outside range [{lo}-{hi}]")
    lo, hi = RANGES["pressure"]
    if not (lo <= p <= hi):
        errors.append(f"Pressure {p} outside range [{lo}-{hi}]")

    return v, t, p, errors


# ─── MODULE 1: Health Check ─────────────────────────────────
@app.route("/health", methods=["GET"])
def health_check():
    """System health endpoint — confirms backend is reachable."""
    return jsonify({
        "status": "healthy",
        "model_loaded": model is not None,
        "database": os.path.exists(DB_PATH),
        "timestamp": datetime.now().isoformat()
    })


# ─── MODULE 2: AI Fault Detection + SQL Logging ─────────────
@app.route("/predict", methods=["POST"])
def predict_fault():
    """Predict whether sensor readings indicate a fault.
    Uses a hybrid approach: rule-based range check + ML anomaly score."""
    try:
        data = request.get_json()
        v, t, p, range_errors = validate_sensor_data(data)

        logger.info("Prediction request — V=%.4f  T=%.1f  P=%.2f", v, t, p)

        # ML prediction: Isolation Forest anomaly score
        features = np.array([[v, t, p]])
        ml_prediction = model.predict(features)[0]      # 1 = normal, -1 = anomaly
        anomaly_score = model.decision_function(features)[0]

        # Hybrid decision: combine rule-based + ML
        is_normal = (len(range_errors) == 0) and (ml_prediction == 1)

        if is_normal:
            result = "NORMAL ✅"
            confidence = min(1.0, max(0.0, (anomaly_score + 0.5)))
            logger.info("Result: NORMAL (confidence: %.2f)", confidence)
        else:
            result = "FAULT DETECTED 🚨"
            confidence = min(1.0, max(0.0, (0.5 - anomaly_score)))
            reasons = range_errors if range_errors else ["ML anomaly detected"]
            logger.warning("Result: FAULT — %s (confidence: %.2f)", ", ".join(reasons), confidence)

        # Save to database
        with get_db() as conn:
            conn.execute(
                "INSERT INTO FaultLog (vibration, temperature, pressure, status, confidence) VALUES (?, ?, ?, ?, ?)",
                (v, t, p, result, round(confidence, 3))
            )
            conn.commit()
        logger.info("Record saved to database")

        return jsonify({
            "vibration": str(v),
            "temperature": str(t),
            "pressure": str(p),
            "status": result,
            "confidence": round(confidence, 3),
            "anomaly_score": round(float(anomaly_score), 4)
        })

    except ValueError as ve:
        logger.error("Validation error: %s", ve)
        return jsonify({"error": "Validation error", "message": str(ve)}), 400
    except Exception as e:
        logger.error("Processing error: %s", e, exc_info=True)
        return jsonify({"error": "Processing error", "message": str(e)}), 500


# ─── MODULE 3: Database Access ───────────────────────────────
@app.route("/getdata", methods=["GET"])
def get_data():
    """Retrieve prediction history, most recent first (max 100)."""
    try:
        with get_db() as conn:
            cursor = conn.execute("""
                SELECT id, vibration, temperature, pressure, status, confidence, timestamp
                FROM FaultLog
                ORDER BY timestamp DESC
                LIMIT 100
            """)
            records = []
            for row in cursor:
                records.append({
                    "id": row["id"],
                    "vibration": str(row["vibration"]),
                    "temperature": str(row["temperature"]),
                    "pressure": str(row["pressure"]),
                    "status": row["status"],
                    "confidence": row["confidence"] or 0.0,
                    "timestamp": row["timestamp"]
                })
        logger.info("Retrieved %d records from database", len(records))
        return jsonify(records)
    except Exception as e:
        logger.error("Database read error: %s", e, exc_info=True)
        return jsonify({"error": "Database error", "message": str(e)}), 500


# ─── MODULE 4: Analytics ─────────────────────────────────────
@app.route("/stats", methods=["GET"])
def get_stats():
    """Return aggregated statistics for the dashboard."""
    try:
        with get_db() as conn:
            total = conn.execute("SELECT COUNT(*) FROM FaultLog").fetchone()[0]
            normal = conn.execute("SELECT COUNT(*) FROM FaultLog WHERE status LIKE '%NORMAL%'").fetchone()[0]
            faults = total - normal
            avg_conf = conn.execute("SELECT AVG(confidence) FROM FaultLog").fetchone()[0] or 0.0
            latest = conn.execute(
                "SELECT status, timestamp FROM FaultLog ORDER BY timestamp DESC LIMIT 1"
            ).fetchone()

        return jsonify({
            "total_predictions": total,
            "normal_count": normal,
            "fault_count": faults,
            "fault_rate": round((faults / total * 100), 1) if total > 0 else 0.0,
            "avg_confidence": round(avg_conf, 3),
            "last_prediction": {
                "status": latest["status"] if latest else None,
                "timestamp": latest["timestamp"] if latest else None
            }
        })
    except Exception as e:
        logger.error("Stats error: %s", e, exc_info=True)
        return jsonify({"error": "Stats error", "message": str(e)}), 500


# ─── MODULE 5: Delete Record ─────────────────────────────────
@app.route("/delete/<int:record_id>", methods=["DELETE"])
def delete_record(record_id):
    """Delete a specific prediction record by ID."""
    try:
        with get_db() as conn:
            result = conn.execute("DELETE FROM FaultLog WHERE id = ?", (record_id,))
            conn.commit()
            if result.rowcount == 0:
                return jsonify({"error": "Not found", "message": f"Record {record_id} not found"}), 404
        logger.info("Deleted record #%d", record_id)
        return jsonify({"message": f"Record {record_id} deleted successfully"})
    except Exception as e:
        logger.error("Delete error: %s", e, exc_info=True)
        return jsonify({"error": "Delete error", "message": str(e)}), 500


# ─── MODULE 6: Clear All Records ─────────────────────────────
@app.route("/clear", methods=["DELETE"])
def clear_records():
    """Clear all prediction history from the database."""
    try:
        with get_db() as conn:
            count = conn.execute("SELECT COUNT(*) FROM FaultLog").fetchone()[0]
            conn.execute("DELETE FROM FaultLog")
            conn.commit()
        logger.info("Cleared %d records from database", count)
        return jsonify({"message": f"Cleared {count} records successfully", "deleted_count": count})
    except Exception as e:
        logger.error("Clear error: %s", e, exc_info=True)
        return jsonify({"error": "Clear error", "message": str(e)}), 500


# ─── Entry Point ─────────────────────────────────────────────
if __name__ == "__main__":
    logger.info("=" * 50)
    logger.info("  AI Fault Detection System — Backend Started")
    logger.info("  Endpoints:")
    logger.info("    POST /predict      — Fault prediction")
    logger.info("    GET  /getdata      — Prediction history")
    logger.info("    GET  /stats        — Analytics dashboard")
    logger.info("    GET  /health       — Health check")
    logger.info("    DEL  /delete/<id>  — Delete record")
    logger.info("    DEL  /clear        — Clear all records")
    logger.info("=" * 50)
    app.run(debug=True)
