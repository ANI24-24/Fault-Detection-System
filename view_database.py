import sqlite3
from tabulate import tabulate  # (for nice table display, optional)

# Connect to the database
conn = sqlite3.connect('fault_data.db')
cursor = conn.cursor()

# Fetch all records
cursor.execute("SELECT * FROM FaultLog")
rows = cursor.fetchall()

# If there are no records
if not rows:
    print("⚠️ No records found in the database.")
else:
    # Print records in a table format
    headers = ["ID", "Vibration", "Temperature", "Pressure", "Status"]
    print(tabulate(rows, headers=headers, tablefmt="fancy_grid"))

conn.close()
