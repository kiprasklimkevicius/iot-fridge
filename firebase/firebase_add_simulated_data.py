import firebase_admin
from firebase_admin import credentials
from firebase_admin import db
import os
import time
import random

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
    ref_door = ref.child('door')
    
    timestamp = int(time.time() * 1000)

    # Simulate adding food items
    food_bank = ['apple', 'banana', 'orange', 'durian']
    new_food = {}
    for i in range(len(food_bank)-1):
        current_food = food_bank[i]
        rand_quantity = random.randint(0,5)
        if rand_quantity == 0: continue
        new_food[i] = {
            'food': current_food,
            'quantity': rand_quantity
        }
    ref_food.child(str(timestamp)).set(new_food)

    # Simulate adding humidity and temperature readings
    rand_humidity = random.randint(30, 80)
    rand_temperature = random.randint(5, 10)
    ref_humidity.child(str(timestamp)).set(rand_humidity)
    ref_temperature.child(str(timestamp)).set(rand_temperature)
    door_entry = {}
    door_entry['state'] = "open"
    door_entry['latest'] = str(timestamp)
    ref_door.child(str(timestamp)).set(door_entry)

    print("Simulated data added successfully.")

except FileNotFoundError:
    print(f"Error: Service account key file not found at '{service_account_key_path}'.")
except Exception as e:
    print(f"An error occurred: {e}")