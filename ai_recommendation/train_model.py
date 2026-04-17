import pandas as pd
import numpy as np
from sklearn.model_selection import train_test_split
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import classification_report, accuracy_score
import joblib

def train_recommender():
    print("Loading dataset...")
    df = pd.read_csv('interactions.csv')
    
    # Features: distance, skill_match
    # Target: interested
    X = df[['distance', 'skill_match']]
    y = df['interested']
    
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)
    
    print(f"Training on {len(X_train)} samples...")
    model = RandomForestClassifier(n_estimators=100, random_state=42)
    model.fit(X_train, y_train)
    
    # Evaluate
    y_pred = model.predict(X_test)
    print("\nModel Performance:")
    print(f"Accuracy: {accuracy_score(y_test, y_pred):.2f}")
    print("\nClassification Report:")
    print(classification_report(y_test, y_pred))
    
    # Save the model
    model_filename = 'match_recommender.pkl'
    joblib.dump(model, model_filename)
    print(f"\nModel saved as {model_filename}")

if __name__ == "__main__":
    train_recommender()
