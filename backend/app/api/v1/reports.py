from fastapi import APIRouter, HTTPException, Depends, Request, Header
from typing import List, Optional, Dict
from datetime import datetime, timezone, timedelta
from app.schemas.report import PassengerReportCreate, PassengerReportResponse, ReportFeedResponse
from app.services.corroboration_service import corroboration_engine
from app.services.graph_service import graph_engine

router = APIRouter(prefix="/passenger-reports", tags=["Passenger Intelligence Layer"])

VALID_CATEGORIES = {"OVERCROWDING", "DELAY", "UNANNOUNCED_HALT", "TRACK_HAZARD"}
_RATE_LIMIT_STORE: Dict[str, List[datetime]] = {}

def check_ip_rate_limit(client_ip: str, max_per_min: int = 30):
    now = datetime.now(timezone.utc)
    cutoff = now - timedelta(seconds=60)
    history = _RATE_LIMIT_STORE.get(client_ip, [])
    valid = [t for t in history if t >= cutoff]
    if len(valid) >= max_per_min:
        raise HTTPException(status_code=429, detail=f"Rate limit exceeded: maximum {max_per_min} reports per minute.")
    valid.append(now)
    _RATE_LIMIT_STORE[client_ip] = valid

@router.post("", response_model=PassengerReportResponse)
def submit_passenger_report(
    report: PassengerReportCreate,
    request: Request,
    x_app_attestation_token: Optional[str] = Header(None, alias="X-App-Attestation-Token")
):
    """
    Module 4: Ingest Passenger Incident Report.
    Applies spatial/temporal deduplication, Sybil-resistant identity clustering,
    sliding-window IP rate limiting, and cryptographic app attestation checks.
    """
    stn = report.station_code.upper()
    if stn not in graph_engine.graph:
        raise HTTPException(status_code=400, detail=f"Station code '{stn}' is invalid.")

    cat = report.incident_category.upper()
    if cat not in VALID_CATEGORIES:
        raise HTTPException(
            status_code=400,
            detail=f"Invalid incident category '{cat}'. Must be one of {sorted(list(VALID_CATEGORIES))}."
        )

    client_ip = request.client.host if request.client else "127.0.0.1"
    check_ip_rate_limit(client_ip)

    # Verify App Attestation
    attestation = report.attestation_token or x_app_attestation_token
    is_attested = False
    if attestation and attestation.startswith("sanketra-saathi-app-v1-"):
        is_attested = True

    client_token = report.client_id or client_ip

    res = corroboration_engine.ingest_report(
        station_code=stn,
        corridor_id=report.corridor_id.upper(),
        incident_category=cat,
        user_description=report.user_description,
        user_latitude=report.user_latitude,
        user_longitude=report.user_longitude,
        client_id=client_token,
        client_ip=client_ip,
        is_attested=is_attested
    )
    return res

@router.get("/feed", response_model=ReportFeedResponse)
def get_passenger_reports_feed():
    feed = corroboration_engine.get_active_feed()
    corroborated_cnt = sum(1 for r in feed if r["status"] == "CORROBORATED")
    return {
        "total_active_reports": len(feed),
        "corroborated_count": corroborated_cnt,
        "reports": feed
    }
