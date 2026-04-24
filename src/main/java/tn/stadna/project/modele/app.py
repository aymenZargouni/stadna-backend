from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import pandas as pd

app = Flask(__name__)
CORS(app)

model     = joblib.load("model.pkl")
cert_enc  = joblib.load("cert_encoder.pkl")
status_enc = joblib.load("status_encoder.pkl")

# Affiche les valeurs connues par les encodeurs au démarrage
print("✅ Certifications connues :", list(cert_enc.classes_))
print("✅ Statuts connus         :", list(status_enc.classes_))


@app.route("/predict", methods=["POST"])
def predict():
    try:
        data = request.json
        print("📥 Reçu :", data)

        if not data:
            return jsonify({"error": "No JSON received"}), 400

        experience = data.get("experienceYears")
        cert_raw   = data.get("certificationLevel")
        status_raw = data.get("status")

        if experience is None or cert_raw is None or status_raw is None:
            return jsonify({"error": "Missing fields"}), 400

        # Vérification que les valeurs sont connues
        if cert_raw not in cert_enc.classes_:
            return jsonify({
                "error": f"Certification inconnue : '{cert_raw}'. Valeurs acceptées : {list(cert_enc.classes_)}"
            }), 400

        if status_raw not in status_enc.classes_:
            return jsonify({
                "error": f"Statut inconnu : '{status_raw}'. Valeurs acceptées : {list(status_enc.classes_)}"
            }), 400

        cert   = cert_enc.transform([cert_raw])[0]
        status = status_enc.transform([status_raw])[0]

        sample = pd.DataFrame([{
            "experience_years":    experience,
            "certification_level": cert,
            "status":              status
        }])

        prediction = model.predict(sample)[0]
        proba      = model.predict_proba(sample)[0][1]

        print(f"✅ Résultat : isGoodReferee={bool(prediction)}, score={round(float(proba), 2)}")

        return jsonify({
            "isGoodReferee": bool(prediction),
            "score":         round(float(proba), 2)
        })

    except Exception as e:
        print("❌ Erreur :", str(e))
        return jsonify({"error": str(e)}), 500


if __name__ == "__main__":
    print("🚀 Flask is starting on http://localhost:5000")
    app.run(debug=True)