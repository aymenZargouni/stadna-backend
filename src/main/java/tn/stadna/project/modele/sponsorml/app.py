import os
import pandas as pd
from flask import Flask, request, jsonify
from flask_cors import CORS
import pickle
import numpy as np
import json

app = Flask(__name__)
CORS(app)

BASE_DIR = os.path.dirname(os.path.abspath(__file__))

# Charger modele et encoders
with open(os.path.join(BASE_DIR, "model.pkl"), "rb") as f:
    model = pickle.load(f)

with open(os.path.join(BASE_DIR, "encoders.pkl"), "rb") as f:
    encoders = pickle.load(f)

with open(os.path.join(BASE_DIR, "classes.json"), "r", encoding="utf-8") as f:
    classes = json.load(f)

# Charger dataset une seule fois
df_dataset = pd.read_csv(os.path.join(BASE_DIR, "sponsor_budget_dataset.csv"))

le_size    = encoders["le_size"]
le_event   = encoders["le_event"]
le_company = encoders["le_company"]
le_sector  = encoders["le_sector"]

def safe_encode(encoder, value, default_idx=0):
    try:
        return encoder.transform([value])[0]
    except ValueError:
        return default_idx

@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "model": "RandomForest", "dataset": "497 societes tunisiennes"})

@app.route("/classes", methods=["GET"])
def get_classes():
    return jsonify(classes)

@app.route("/company-info/<company_name>", methods=["GET"])
def get_company_info(company_name):
    result = df_dataset[df_dataset["company_name"].str.lower() == company_name.lower()]
    if result.empty:
        return jsonify({"found": False}), 404
    row = result.iloc[0]
    return jsonify({
        "found": True,
        "companyName": row["company_name"],
        "capital": float(row["capital"]),
        "marketSize": row["market_size"],
        "sector": row["sector"]
    })

@app.route("/companies/search", methods=["GET"])
def search_companies():
    query = request.args.get("q", "").lower()
    if len(query) < 2:
        return jsonify([])
    matches = df_dataset[df_dataset["company_name"].str.lower().str.contains(query)][
        ["company_name", "capital", "market_size", "sector"]
    ].drop_duplicates("company_name").head(10)
    return jsonify(matches.to_dict(orient="records"))

@app.route("/predict-budget", methods=["POST"])
def predict_budget():
    try:
        data = request.json
        if not data:
            return jsonify({"error": "Body JSON requis"}), 400

        company_name = data.get("companyName", "").strip()
        sector       = data.get("sector", "").strip().lower()
        capital      = float(data.get("capital", 0))
        market_size  = data.get("marketSize", "medium").strip().lower()
        event_type   = data.get("eventType", "MATCH").strip().upper()

        if capital <= 0:
            return jsonify({"error": "Le capital doit etre positif"}), 400
        if event_type not in ["MATCH", "TOURNOI"]:
            return jsonify({"error": "eventType doit etre MATCH ou TOURNOI"}), 400
        if market_size not in ["small", "medium", "large"]:
            return jsonify({"error": "marketSize doit etre small, medium ou large"}), 400

        company_known = company_name in le_company.classes_
        company_enc   = safe_encode(le_company, company_name, default_idx=len(le_company.classes_) // 2)
        sector_enc    = safe_encode(le_sector,  sector,       default_idx=0)
        size_enc      = le_size.transform([market_size])[0]
        event_enc     = le_event.transform([event_type])[0]

        X = np.array([[company_enc, sector_enc, capital, size_enc, event_enc]])
        prediction = max(0, round(float(model.predict(X)[0]), 2))

        if capital >= 200 and company_known:
            confidence = "haute"
            confidence_pct = 92
        elif capital >= 50:
            confidence = "moyenne"
            confidence_pct = 75
        else:
            confidence = "faible"
            confidence_pct = 55

        return jsonify({
            "predictedBudget": prediction,
            "currency":        "TND",
            "companyName":     company_name,
            "sector":          sector,
            "eventType":       event_type,
            "marketSize":      market_size,
            "capital":         capital,
            "confidence":      confidence,
            "confidencePct":   confidence_pct,
            "companyKnown":    company_known
        })

    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/predict-budget/batch", methods=["POST"])
def predict_batch():
    try:
        items = request.json
        if not isinstance(items, list):
            return jsonify({"error": "Body doit etre une liste"}), 400
        results = []
        for item in items:
            company_name = item.get("companyName", "").strip()
            sector       = item.get("sector", "").strip().lower()
            capital      = float(item.get("capital", 0))
            market_size  = item.get("marketSize", "medium").strip().lower()
            event_type   = item.get("eventType", "MATCH").strip().upper()
            company_enc  = safe_encode(le_company, company_name)
            sector_enc   = safe_encode(le_sector,  sector)
            size_enc     = le_size.transform([market_size])[0] if market_size in le_size.classes_ else 1
            event_enc    = le_event.transform([event_type])[0] if event_type in le_event.classes_ else 0
            X = np.array([[company_enc, sector_enc, capital, size_enc, event_enc]])
            prediction = max(0, round(float(model.predict(X)[0]), 2))
            results.append({
                "companyName":     company_name,
                "eventType":       event_type,
                "predictedBudget": prediction,
                "currency":        "TND"
            })
        return jsonify(results)
    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == "__main__":
    print(f"Flask demarrage sur http://localhost:5001")
    print(f"Modele charge : {len(le_company.classes_)} societes tunisiennes")
    app.run(host="0.0.0.0", port=5001, debug=True)