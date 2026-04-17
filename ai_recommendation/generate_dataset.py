import pandas as pd
import numpy as np
import random
from datetime import datetime, timedelta

# Settings
NUM_USERS = 5000
NUM_MATCHES = 1000
NUM_INTERACTIONS = 100000

# Constants
SKILL_LEVELS = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED']
POSITIONS = ['GK', 'CB', 'CM', 'FW']
CITIES = {
    'Tunis': (36.8065, 10.1815),
    'Sousse': (35.8256, 10.6369),
    'Sfax': (34.7400, 10.7600),
    'Bizerte': (37.2744, 9.8739)
}

def generate_users():
    users = []
    for i in range(NUM_USERS):
        city_name = random.choice(list(CITIES.keys()))
        base_lat, base_lon = CITIES[city_name]
        # Add random offset for user location
        lat = base_lat + random.uniform(-0.1, 0.1)
        lon = base_lon + random.uniform(-0.1, 0.1)
        
        users.append({
            'user_id': i + 1,
            'skill_level': random.choice(SKILL_LEVELS),
            'preferred_position': random.choice(POSITIONS),
            'latitude': lat,
            'longitude': lon,
            'max_distance_km': random.choice([5, 10, 20, 50])
        })
    return pd.DataFrame(users)

def generate_matches():
    matches = []
    for i in range(NUM_MATCHES):
        city_name = random.choice(list(CITIES.keys()))
        base_lat, base_lon = CITIES[city_name]
        lat = base_lat + random.uniform(-0.1, 0.1)
        lon = base_lon + random.uniform(-0.1, 0.1)
        
        matches.append({
            'match_id': i + 1,
            'skill_level': random.choice(SKILL_LEVELS + ['ANY']),
            'latitude': lat,
            'longitude': lon,
            'match_type': random.choice(['CASUAL', 'TOURNAMENT'])
        })
    return pd.DataFrame(matches)

def haversine(lat1, lon1, lat2, lon2):
    # Distance between two points in km
    R = 6371
    phi1, phi2 = np.radians(lat1), np.radians(lat2)
    dphi = np.radians(lat2 - lat1)
    dlambda = np.radians(lon2 - lon1)
    a = np.sin(dphi/2)**2 + np.cos(phi1)*np.cos(phi2)*np.sin(dlambda/2)**2
    return 2 * R * np.arctan2(np.sqrt(a), np.sqrt(1 - a))

def skill_to_id(skill):
    mapping = {'ANY': 0, 'BEGINNER': 1, 'INTERMEDIATE': 2, 'ADVANCED': 3}
    return mapping.get(skill, 0)

def generate_interactions(users, matches):
    interactions = []
    for _ in range(NUM_INTERACTIONS):
        user = users.sample(1).iloc[0]
        match = matches.sample(1).iloc[0]
        
        dist = haversine(user['latitude'], user['longitude'], match['latitude'], match['longitude'])
        
        # Sharper logic: High rewards for precision
        score = 0.5
        if dist < 2: score += 0.5    # Perfect Proximity
        elif dist < 10: score += 0.3 # Good Proximity
        elif dist > 40: score -= 0.8 # Way too far
        
        if match['skill_level'] == 'ANY' or match['skill_level'] == user['skill_level']:
            score += 0.4
        else:
            score -= 0.6
            
        similar_count = random.randint(0, 5)
        max_players = random.choice([6, 8, 10, 12, 22])
        score += (similar_count / max_players) * 0.1
            
        score += random.uniform(-0.02, 0.02) # Low noise for clarity
        interested = 1 if score > 0.7 else 0
        
        interactions.append({
            'user_lat': user['latitude'],
            'user_lon': user['longitude'],
            'match_lat': match['latitude'],
            'match_lon': match['longitude'],
            'user_skill': skill_to_id(user['skill_level']),
            'match_skill': skill_to_id(match['skill_level']),
            'similar_count': similar_count,
            'max_players': max_players,
            'interested': interested
        })
    return pd.DataFrame(interactions)

if __name__ == "__main__":
    print("Generating pure-feature dataset...")
    df_users = generate_users()
    df_matches = generate_matches()
    df_interactions = generate_interactions(df_users, df_matches)
    
    df_interactions.to_csv('interactions.csv', index=False)
    print(f"Success! Generated {NUM_INTERACTIONS} interactions with 8 raw features.")
