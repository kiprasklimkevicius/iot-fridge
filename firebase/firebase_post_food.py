import firebase_admin
from firebase_admin import credentials
from firebase_admin import db
import os
import time # For generating a simple timestamp
import random

# Assume initialization has already happened (e.g., using GOOGLE_APPLICATION_CREDENTIALS)

service_account_key_path = 'firebase/iot-fridge-21bdb-firebase-adminsdk-fbsvc-101293b4c6.json' # Make sure this path is correct or use env var
database_url = 'https://iot-fridge-21bdb-default-rtdb.europe-west1.firebasedatabase.app/'

try:
    if not firebase_admin._apps:
        cred = credentials.Certificate(service_account_key_path)
        firebase_admin.initialize_app(cred, {
            'databaseURL': database_url
        })
    print("Firebase Admin SDK initialized.")

    # Get a reference to the 's1' node
    s1_ref = db.reference('/food')

    # print("\n--- Adding data using push() (auto-generated key) ---")
    # # This will create a new unique child under /s1 with the provided data
    # # It's good practice to include a server-side timestamp for ordering
    # new_data_push = {
    #     'sensor_type': 'temperature',
    #     'value': random.randint(30,60),
    #     'timestamp': int(time.time() * 1000) # Current Unix timestamp in milliseconds
    # }
    # new_entry_ref = s1_ref.push(new_data_push)
    # print(f"Added new data with auto-generated key: {new_entry_ref.key}")
    # print(f"Data added: {new_data_push}")

    print("\n--- Adding data using set() (specific key) ---")
    # This will create or overwrite a child named 'my_custom_item' under /s1
    # Be careful not to overwrite existing important data!
    specific_key = str(int(time.time() * 1000))

    food_bank = ['apple', 'bannana', 'clementine', 'durian']
    rand_food_1 = food_bank[random.randint(0, len(food_bank)-1)]
    rand_quantity_1 = random.randint(1,5)
    rand_food_2 = food_bank[random.randint(0, len(food_bank)-1)]
    rand_quantity_2 = random.randint(1,5)
    

    new_data_set = [
        {
            'food': rand_food_1,
            'quantity': rand_quantity_1
        },
        {
            'food': rand_food_2,
            'quantity': rand_quantity_2
        }
    ]

    s1_ref.child(specific_key).set(new_data_set)
    print(f"Added or updated data at key '{specific_key}': {new_data_set}")

    # You can also use set() directly on s1_ref if you want to overwrite EVERYTHING under /s1
    # s1_ref.set({'completely_new_data': 'this would replace everything under s1'})

except FileNotFoundError:
    print(f"Error: Service account key file not found at '{service_account_key_path}'.")
except Exception as e:
    print(f"An error occurred: {e}")