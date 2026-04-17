import pandas as pd
import numpy as np
from sklearn.model_selection import train_test_split
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import accuracy_score, classification_report
import joblib
import os

# 1. Data Acquisition
print("--- 1. Data Acquisition ---")
weather_path = '../weather.csv'
traffic_path = '../traffic_data.csv'

try:
    weather_df = pd.read_csv(weather_path)
    traffic_df = pd.read_csv(traffic_path)
    print("Successfully loaded weather.csv and traffic_data.csv")
except Exception as e:
    print(f"Error loading datasets: {e}")
    exit(1)

# 2. Data Preprocessing
print("\n--- 2. Data Preprocessing ---")
# Keep relevant numerical columns for weather
# Use Rainfall, WindGustSpeed, MaxTemp, Humidity3pm
weather_cols = ['Rainfall', 'WindGustSpeed', 'MaxTemp', 'Humidity3pm']
for col in weather_cols:
    if col in weather_df.columns:
        weather_df[col] = pd.to_numeric(weather_df[col], errors='coerce')
        weather_df[col].fillna(weather_df[col].mean(), inplace=True) # Impute missing values

# Keep relevant for traffic
traffic_cols = ['Vehicles', 'Accidents']
for col in traffic_cols:
    if col in traffic_df.columns:
        traffic_df[col] = pd.to_numeric(traffic_df[col], errors='coerce')
        traffic_df[col].fillna(traffic_df[col].mean(), inplace=True)

# Generate synthetic combinations (Cross-join random sample for a dataset of 5000 instances)
sample_size = 5000
weather_sample = weather_df[weather_cols].sample(n=sample_size, replace=True).reset_index(drop=True)
traffic_sample = traffic_df[traffic_cols].sample(n=sample_size, replace=True).reset_index(drop=True)

# Combine into a single ML dataset
dataset = pd.concat([weather_sample, traffic_sample], axis=1)

# Synthetic Target Engineering with Probabilistic Noise for "Warning" States
import random
def is_match_possible(row):
    # Extreme weather guarantees cancellation (DANGER)
    if row['Rainfall'] > 15.0 or row['WindGustSpeed'] > 60.0:
        return 0 
    if row['Accidents'] >= 1 or row['Vehicles'] > 450:
        return 0 

    # Moderate conditions introduce ambiguity (creates WARNING probabilities like 0.4 to 0.6)
    if row['Rainfall'] > 5.0 or (row['Vehicles'] > 200 and row['Vehicles'] <= 450):
        return random.choice([0, 1]) 

    # Pristine conditions guarantee occurrence (SAFE)
    return 1

dataset['match_possible'] = dataset.apply(is_match_possible, axis=1)

X = dataset[weather_cols + traffic_cols]
y = dataset['match_possible']
print("Target Distribution:")
print(y.value_counts())

# 3. Training Model and Evaluation
print("\n--- 3. Training Model and Evaluation ---")
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

# Train the model
model = RandomForestClassifier(n_estimators=100, max_depth=10, random_state=42)
model.fit(X_train, y_train)

# Evaluate
y_pred = model.predict(X_test)
acc = accuracy_score(y_test, y_pred)
print(f"Accuracy Score: {acc * 100:.2f}%")
print("\nClassification Report:")
print(classification_report(y_test, y_pred))

# Save the Model
os.makedirs('models', exist_ok=True)
model_path = 'models/probability_model.pkl'
joblib.dump(model, model_path)
print(f"Model successfully saved to {model_path}")
