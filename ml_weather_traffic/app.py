from flask import Flask, request, jsonify
import joblib
import pandas as pd
import os

app = Flask(__name__)

# Load the model
try:
    model_path = os.path.join(os.path.dirname(__file__), 'models/probability_model.pkl')
    model = joblib.load(model_path)
    print("Model loaded successfully!")
except Exception as e:
    print(f"Error loading model: {e}")
    model = None

@app.route('/predict_match_probability', methods=['POST'])
def predict():
    if model is None:
        return jsonify({'error': 'Model not loaded on server side.'}), 500
    
    try:
        data = request.json
        # Expected features: ['Rainfall', 'WindGustSpeed', 'MaxTemp', 'Humidity3pm', 'Vehicles', 'Accidents']
        # Provide defaults just in case
        features = {
            'Rainfall': float(data.get('Rainfall', 0.0)),
            'WindGustSpeed': float(data.get('WindGustSpeed', 15.0)),
            'MaxTemp': float(data.get('MaxTemp', 25.0)),
            'Humidity3pm': float(data.get('Humidity3pm', 50.0)),
            'Vehicles': float(data.get('Vehicles', 100.0)),
            'Accidents': float(data.get('Accidents', 0.0))
        }
        
        # Convert to DataFrame to match training column names and ordering
        df = pd.DataFrame([features])
        
        # Get probabilities - predict_proba returns [[prob_0, prob_1]]
        probability_happens = model.predict_proba(df)[0][1]
        
        # Generate Verdict based on thresholds
        if probability_happens > 0.7:
            verdict = "SAFE"
        elif probability_happens > 0.3:
            verdict = "WARNING"
        else:
            verdict = "DANGER"

        return jsonify({
            'probability': probability_happens,
            'verdict': verdict,
            'features_processed': features
        })
        
    except Exception as e:
        return jsonify({'error': str(e)}), 400

if __name__ == '__main__':
    # Run the Flask app on port 5000
    app.run(host='0.0.0.0', port=5000, debug=True)
