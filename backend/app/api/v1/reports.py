from fastapi import APIRouter, HTTPException, Depends, Request
from typing import List
from app.schemas.report import PassengerReportCreate, PassengerReportResponse, ReportFeedResponse
from app.services.corroboration_service import corroboration_engine
from app.services.graph_service import graph_engine

router = APIRouter(prefix="/passenger-reports", tags=["Passenger Intelligence Layer"])

@router.post("", response_model=PassengerReportResponse)
def submit_passenger_report(report: PassengerReportCreate, request: Request):
    """
    Module 4: Ingest Passenger Incident Report.
    Applies spatial/temporal deduplication, cluster grouping, and reliability scoring.
    """
    stn = report.station_code.upper()
    if stn not in graph_engine.graph:
        raise HTTPException(status_code=400, detail=f"Station code '{stn}' is invalid.")

    client_token = report.client_id or (request.client.host if request.client else "anonymous_client")

    res = corroboration_engine.ingest_report(
        station_code=stn,
        corridor_id=report.corridor_id.upper(),
        incident_category=report.incident_category.upper(),
        user_description=report.user_description,
        user_latitude=report.user_latitude,
        user_longitude=report.user_longitude,
        client_id=client_token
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
