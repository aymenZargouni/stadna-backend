import pandas as pd
from sqlalchemy import create_engine
from sklearn.preprocessing import LabelEncoder
from sklearn.model_selection import train_test_split
from sklearn.linear_model import LogisticRegression
import joblib

# DB
engine = create_engine("mysql+pymysql://root:@localhost:3306/stadna-pi")

query = "SELECT experience_years, certification_level, status FROM arbitrage"
data = pd.read_sql(query, engine)

print("📊 Data loaded")
print("Statuts uniques    :", data["status"].unique())
print("Certifications     :", data["certification_level"].unique())

# ======================================================
# Encoding
# ======================================================

le_cert   = LabelEncoder()
le_status = LabelEncoder()

data["certification_level"] = le_cert.fit_transform(data["certification_level"].astype(str))
data["status"]              = le_status.fit_transform(data["status"].astype(str))



cert_scores   = {"NATIONAL": 40, "REGIONAL": 20, "LOCAL": 10}
status_values = list(le_status.classes_)   # ordre réel après fit

def compute_score(row_orig):
    cert_label   = le_cert.inverse_transform([int(row_orig["certification_level"])])[0]
    status_label = le_status.inverse_transform([int(row_orig["status"])])[0]

    score = 0

    # certification
    score += cert_scores.get(cert_label, 10)

    # expérience (3 pts/an, max 30)
    score += min(int(row_orig["experience_years"]) * 3, 30)

    # statut
    if status_label == "SUSPENDED":
        score = score * 0.5          # − 50 %
    elif status_label == "INACTIVE":
        score = max(0, score - 15)

    return score

data["score"] = data.apply(compute_score, axis=1)

# Label : bon arbitre si score >= 35
data["label"] = (data["score"] >= 35).astype(int)

print("\nRépartition des labels (0 = non recommandé, 1 = bon arbitre):")
print(data["label"].value_counts())
print("\nAperçu scores:")
print(data[["experience_years", "certification_level", "status", "score", "label"]].head(10))

# ======================================================
# Features / target
# ======================================================

X = data[["experience_years", "certification_level", "status"]]
y = data["label"]

# ======================================================
# Train
# ======================================================

X_train, X_test, y_train, y_test = train_test_split(
    X, y, test_size=0.2, random_state=42
)

model = LogisticRegression()
model.fit(X_train, y_train)

# ======================================================
# Save
# ======================================================

joblib.dump(model, "model.pkl")
joblib.dump(le_cert,   "cert_encoder.pkl")
joblib.dump(le_status, "status_encoder.pkl")

print("\n✅ Modèle sauvegardé")
print("🎯 Accuracy:", model.score(X_test, y_test))