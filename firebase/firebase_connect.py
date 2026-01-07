import firebase_admin
from firebase_admin import credentials
from firebase_admin import db
import os

# Set the path to your service account key file
# It's recommended to store this path as an environment variable
# For example: os.environ.get("FIREBASE_SERVICE_ACCOUNT_KEY_PATH")
# Replace 'path/to/your/serviceAccountKey.json' with the actual path to your downloaded JSON file.
service_account_key_path = 'firebase/iot-fridge-21bdb-firebase-adminsdk-fbsvc-101293b4c6.json'

# Your Firebase Realtime Database URL
# This is the database URL you provided earlier
database_url = 'https://iot-fridge-21bdb-default-rtdb.europe-west1.firebasedatabase.app/'

try:
    # Initialize the app with a service account credential and your database URL
    # If an app is already initialized, it will use the existing one or raise an error if options differ.
    if not firebase_admin._apps: # Check if app is not already initialized
        cred = credentials.Certificate(service_account_key_path)
        firebase_admin.initialize_app(cred, {
            'databaseURL': database_url
        })
        print("Firebase Admin SDK initialized successfully.")
    else:
        print("Firebase Admin SDK already initialized.")

    # Get a reference to the Realtime Database
    ref = db.reference('/') # This refers to the root of your database

    # Get data from the 's1' path (what you referred to as 's1 table')
    # The .get() method performs a blocking read and returns the data once.
    # In Realtime Database, there are no "tables," so "s1" would be a node/key in your JSON tree.
    s1_data = ref.child('s1').get()

    if s1_data:
        print("\nData from /s1:")
        print(s1_data)
    else:
        print("\nNo data found at /s1.")

    food_data = ref.child('food').get()

    if food_data:
        print("\nData from /food:")
        print(food_data)
    else:
        print("\nNo data found at /food.")

except FileNotFoundError:
    print(f"Error: Service account key file not found at '{service_account_key_path}'.")
    print("Please ensure the path is correct and the file exists.")
except Exception as e:
    print(f"An error occurred: {e}")