import pandas as pd
import numpy as np
from sklearn.ensemble import ExtraTreesClassifier
from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType
import onnx

def train_and_export():
    print("Loading EXPERT raw features dataset...")
    df = pd.read_csv('interactions.csv')
    
    # Raw Features (8 columns)
    features = ['user_lat', 'user_lon', 'match_lat', 'match_lon', 'user_skill', 'match_skill', 'similar_count', 'max_players']
    X = df[features].astype(np.float32)
    y = df['interested']
    
    print(f"Training EXPERT AI Model on {len(X)} samples...")
    # ExtraTrees is more robust to high-variance numerical data (GPS)
    model = ExtraTreesClassifier(n_estimators=200, max_depth=15, random_state=42)
    model.fit(X, y)
    
    # Convert to ONNX format
    print("Converting model to ONNX (8 Features)...")
    initial_type = [('float_input', FloatTensorType([None, 8]))]
    onnx_model = convert_sklearn(model, initial_types=initial_type)
    
    # Save the model
    with open("match_recommender.onnx", "wb") as f:
        f.write(onnx_model.SerializeToString())
        
    print("Success! Model exported as 'match_recommender.onnx'")

if __name__ == "__main__":
    train_and_export()
