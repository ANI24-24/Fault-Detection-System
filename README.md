# AI-Based Fault Detection System

A real-time industrial sensor monitoring and anomaly detection system that combines **rule-based range validation** with **machine learning (Isolation Forest)** to detect faults in vibration, temperature, and pressure sensor data.

![Java](https://img.shields.io/badge/Frontend-JavaFX%2021-007396?style=flat-square&logo=java)
![Python](https://img.shields.io/badge/Backend-Flask-3776AB?style=flat-square&logo=python)
![ML](https://img.shields.io/badge/ML-Scikit--Learn-F7931E?style=flat-square&logo=scikit-learn)
![DB](https://img.shields.io/badge/Database-SQLite-003B57?style=flat-square&logo=sqlite)

---

## Architecture

```
┌──────────────────────────┐       HTTP/JSON       ┌─────────────────────────┐
│   JavaFX Desktop App     │ ◄──────────────────► │   Flask REST API        │
│   (FaultDetectionApp)    │                       │   (app.py)              │
│                          │   POST /predict       │                         │
│  • Sensor input form     │   GET  /getdata       │  • Isolation Forest ML  │
│  • Prediction history    │   GET  /stats         │  • Rule-based checks    │
│  • Live stats dashboard  │   GET  /health        │  • SQLite logging       │
│  • Dark-mode premium UI  │   DEL  /delete/<id>   │  • Analytics engine     │
└──────────────────────────┘   DEL  /clear         └─────────────────────────┘
```

## Features

### Frontend (JavaFX)
- Premium dark-mode UI with glassmorphism design
- Real-time prediction with animated result banners
- Prediction history table with record count
- Live statistics dashboard (Total / Normal / Faults)
- Input validation with range hints and tooltips

### Backend (Flask + ML)
- **Hybrid fault detection**: rule-based range checks + Isolation Forest anomaly detection
- **Confidence scores** for each prediction
- **REST API** with 6 endpoints (predict, history, stats, health, delete, clear)
- **Structured logging** with timestamps
- **SQLite** persistent storage with proper schema

## Sensor Ranges

| Sensor       | Normal Min | Normal Max | Unit  |
|-------------|-----------|-----------|-------|
| Vibration    | 0.01      | 0.06      | m/s²  |
| Temperature  | 60        | 85        | °C    |
| Pressure     | 1.0       | 1.5       | atm   |

## Quick Start

### 1. Install Python dependencies
```bash
pip install -r requirements.txt
```

### 2. Start the backend
```bash
python app.py
```
The API starts at `http://localhost:5000`.

### 3. Compile and run the JavaFX app
```powershell
# Compile
javac --module-path "javafx-sdk-21.0.9\lib" --add-modules javafx.controls -cp "lib\json-20230227.jar;json-simple-1.1.1.jar" FaultDetectionApp.java Record.java

# Run
java --module-path "javafx-sdk-21.0.9\lib" --add-modules javafx.controls -cp ".;lib\json-20230227.jar;json-simple-1.1.1.jar" FaultDetectionApp
```

## API Endpoints

| Method | Endpoint        | Description                    |
|--------|----------------|--------------------------------|
| POST   | `/predict`      | Predict fault from sensor data |
| GET    | `/getdata`      | Get prediction history (100)   |
| GET    | `/stats`        | Aggregated analytics           |
| GET    | `/health`       | System health check            |
| DELETE | `/delete/<id>`  | Delete specific record         |
| DELETE | `/clear`        | Clear all history              |

## Tech Stack

- **Frontend**: Java 21 + JavaFX 21 (desktop GUI)
- **Backend**: Python 3.x + Flask
- **ML Model**: Scikit-learn Isolation Forest
- **Database**: SQLite 3
- **Serialization**: JSON (org.json)

## Project Structure

```
APP_PROJECT/
├── FaultDetectionApp.java   # JavaFX frontend application
├── Record.java              # Table row data model
├── styles.css               # Premium dark-mode CSS theme
├── app.py                   # Flask backend + ML engine
├── fault_model.pkl          # Trained Isolation Forest model
├── fault_data.db            # SQLite prediction database
├── requirements.txt         # Python dependencies
├── javafx-sdk-21.0.9/       # JavaFX SDK
├── lib/                     # Java JAR dependencies
└── README.md                # This file
```

## License

This project is for academic / educational purposes.
