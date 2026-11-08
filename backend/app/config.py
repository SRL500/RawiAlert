from pydantic_settings import BaseSettings, SettingsConfigDict
from typing import List
import os

class Settings(BaseSettings):
    APP_ENV: str = "development"
    APP_DEBUG: bool = True
    APP_NAME: str = "RawiAlert Mumbai Rail Platform"
    APP_VERSION: str = "1.0.0"
    API_V1_STR: str = "/api/v1"
    
    # Database
    DATABASE_URL: str = "sqlite:///./data/mumbai_railway.db"
    
    # CORS
    CORS_ORIGINS: List[str] = [
        "http://localhost:3000",
        "http://localhost:8000",
        "http://10.0.2.2:8000",
        "*"
    ]
    
    # Graph Engine & Disruption
    GRAPH_CACHE_TTL_SECONDS: int = 300
    ALTERNATIVE_ROUTES_MAX_TRANSFERS: int = 2
    INCIDENT_CORROBORATION_THRESHOLD: int = 3
    REPORT_EXPIRY_MINUTES: int = 120
    
    # Data paths
    DATA_DIR: str = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "data"))

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore"
    )

settings = Settings()
