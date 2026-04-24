import joblib
import pandas as pd

model = joblib.load("model.pkl")

sample = pd.DataFrame([{
    "experience_years": 5,
    "certification_level": 2,
    "status": 1
}])

prediction = model.predict(sample)

print("Prediction:", prediction)