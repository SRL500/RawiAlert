from fastapi import APIRouter, HTTPException
from typing import List
import json
import os
from app.config import settings
from app.schemas.station import CorridorResponse

router = APIRouter(prefix="/corridors", tags=["Corridors"])

@router.get("", response_model=List[CorridorResponse])
def list_corridors():
    path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)

@router.get("/{corridor_id}", response_model=CorridorResponse)
def get_corridor(corridor_id: str):
    path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
    with open(path, "r", encoding="utf-8") as f:
        corridors = json.load(f)
    corr = next((c for c in corridors if c["corridor_id"] == corridor_id.upper()), None)
    if not corr:
        raise HTTPException(status_code=404, detail=f"Corridor '{corridor_id}' not found.")
    return corr
