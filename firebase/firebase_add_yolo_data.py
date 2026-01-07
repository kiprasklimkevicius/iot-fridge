from ultralytics import YOLO
from collections import Counter
import firebase_admin
from firebase_admin import credentials
from firebase_admin import db
import os
import time
import random

# Load model
model = YOLO("raspberry_pi\yolo\yolo11n.pt")

# Predict
img_path = "raspberry_pi\yolo\img\how-to-use-refrigerator-crisper-drawers-3x2-1-43ee44c18b0647d2a40e9b809f5ab9d1-3458865866.jpg"
img_path = "firebase\img\orange1.png"
img_path = "firebase\img\orange2.png"
results = model(img_path)
r = results[0]

# Count class occurrences
names = r.names
cls_ids = r.boxes.cls.int().tolist()
counter = Counter(cls_ids)

# Output
""" for cid, cnt in counter.items():
    print(f"{names[cid]}: {cnt}") """

# Firebase setup
service_account_key_path = 'firebase/iot-fridge-21bdb-firebase-adminsdk-fbsvc-101293b4c6.json' # Make sure this path is correct or use env var
database_url = 'https://iot-fridge-21bdb-default-rtdb.europe-west1.firebasedatabase.app/'

try:
    if not firebase_admin._apps:
        cred = credentials.Certificate(service_account_key_path)
        firebase_admin.initialize_app(cred, {
            'databaseURL': database_url
        })
    print("Firebase Admin SDK initialized.")
    
    ref = db.reference("/")
    ref_food = ref.child('food')
    ref_humidity = ref.child('humidity')
    ref_temperature = ref.child('temperature')
    
    timestamp = int(time.time() * 1000)

    # Add food items detected by YOLO
    new_food = {}
    i = 0
    valid_food = ['apple', 'banana', 'orange']
    for cid, cnt in counter.items():
        if names[cid] not in valid_food: continue
        new_food[i] = {
            'food': names[cid],
            'quantity': cnt
        }
        i += 1
    ref_food.child(str(timestamp)).set(new_food)

    # Simulate adding humidity and temperature readings
    rand_humidity = random.randint(30, 80)
    rand_temperature = random.randint(5, 10)
    ref_humidity.child(str(timestamp)).set(rand_humidity)
    ref_temperature.child(str(timestamp)).set(rand_temperature)

    print("Simulated data added successfully.")

except FileNotFoundError:
    print(f"Error: Service account key file not found at '{service_account_key_path}'.")
except Exception as e:
    print(f"An error occurred: {e}")