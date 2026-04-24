import os
import pandas as pd
import numpy as np
from sklearn.ensemble import RandomForestRegressor
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import LabelEncoder
from sklearn.metrics import mean_absolute_error, r2_score, mean_squared_error
import pickle
import json

BASE_DIR = os.path.dirname(os.path.abspath(__file__))

# Charger dataset
df = pd.read_csv(os.path.join(BASE_DIR, "sponsor_budget_dataset.csv"))
print(f"Dataset charge : {df.shape[0]} lignes, {df.shape[1]} colonnes")
print(df.head())

# Encoders
le_size    = LabelEncoder()
le_event   = LabelEncoder()
le_company = LabelEncoder()
le_sector  = LabelEncoder()

df["market_size_enc"]  = le_size.fit_transform(df["market_size"])
df["event_type_enc"]   = le_event.fit_transform(df["event_type"])
df["company_name_enc"] = le_company.fit_transform(df["company_name"])
df["sector_enc"]       = le_sector.fit_transform(df["sector"])

# Features & Target
X = df[["company_name_enc", "sector_enc", "capital", "market_size_enc", "event_type_enc"]]
y = df["budget"]

print(f"Budget min : {y.min():.2f} TND")
print(f"Budget max : {y.max():.2f} TND")

# Split
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

# Modele Random Forest
model = RandomForestRegressor(
    n_estimators=300,
    max_depth=20,
    min_samples_split=3,
    min_samples_leaf=2,
    random_state=42,
    n_jobs=-1
)
model.fit(X_train, y_train)

# Evaluation
y_pred = model.predict(X_test)
print(f"MAE  : {mean_absolute_error(y_test, y_pred):.2f} TND")
print(f"R2   : {r2_score(y_test, y_pred):.4f}")

# Sauvegarder modele
with open(os.path.join(BASE_DIR, "model.pkl"), "wb") as f:
    pickle.dump(model, f)

with open(os.path.join(BASE_DIR, "encoders.pkl"), "wb") as f:
    pickle.dump({
        "le_size":    le_size,
        "le_event":   le_event,
        "le_company": le_company,
        "le_sector":  le_sector
    }, f)

classes = {
    "market_sizes":  le_size.classes_.tolist(),
    "event_types":   le_event.classes_.tolist(),
    "company_names": le_company.classes_.tolist(),
    "sectors":       le_sector.classes_.tolist()
}

with open(os.path.join(BASE_DIR, "classes.json"), "w", encoding="utf-8") as f:
    json.dump(classes, f, ensure_ascii=False, indent=2)

print("Modele sauvegarde avec succes !")
print(f"Fichiers generes dans : {BASE_DIR}")