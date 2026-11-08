from typing import List, Dict, Any, Optional
from datetime import datetime, timezone, timedelta
import uuid

class PassengerCorroborationEngine:
    """
    Module 4: Passenger Intelligence Layer.
    Handles report clustering, deduplication, confidence scoring, and TTL decay.
    Ensures unverified reports are never promoted to official announcements without corroboration.
    """

    def __init__(self, corroboration_threshold: int = 3, ttl_minutes: int = 120):
        self.corroboration_threshold = corroboration_threshold
        self.ttl_minutes = ttl_minutes
        self._in_memory_reports: List[Dict[str, Any]] = []

    def ingest_report(
        self,
        station_code: str,
        corridor_id: str,
        incident_category: str,
        user_description: str,
        user_latitude: Optional[float] = None,
        user_longitude: Optional[float] = None
    ) -> Dict[str, Any]:
        now = datetime.now(timezone.utc)
        expires_at = now + timedelta(minutes=self.ttl_minutes)

        # 1. Prune expired reports
        self._prune_expired(now)

        # 2. Check for cluster match (same station, same category within rolling 15 min window)
        matched_cluster_id = None
        cluster_reports = []

        window_start = now - timedelta(minutes=15)
        for r in self._in_memory_reports:
            if (
                r["station_code"] == station_code
                and r["incident_category"] == incident_category
                and r["created_at"] >= window_start
            ):
                matched_cluster_id = r.get("cluster_id")
                cluster_reports.append(r)

        if not matched_cluster_id:
            matched_cluster_id = f"CLUST_{station_code}_{uuid.uuid4().hex[:6]}"

        report_id = f"REP_{uuid.uuid4().hex[:8]}"
        corroboration_count = len(cluster_reports) + 1

        # Calculate reliability score based on corroboration
        # Single report: 0.35, 2 reports: 0.65, 3+ reports: 0.88+
        base_score = min(0.95, 0.35 + (corroboration_count - 1) * 0.25)
        status = "CORROBORATED" if corroboration_count >= self.corroboration_threshold else "PENDING"

        # Update previous reports in cluster
        for r in cluster_reports:
            r["corroboration_count"] = corroboration_count
            r["reliability_score"] = base_score
            r["status"] = status

        new_report = {
            "report_id": report_id,
            "station_code": station_code,
            "corridor_id": corridor_id,
            "incident_category": incident_category,
            "user_description": user_description,
            "user_latitude": user_latitude,
            "user_longitude": user_longitude,
            "status": status,
            "reliability_score": base_score,
            "corroboration_count": corroboration_count,
            "cluster_id": matched_cluster_id,
            "created_at": now,
            "expires_at": expires_at
        }

        self._in_memory_reports.append(new_report)
        return new_report

    def get_active_feed(self) -> List[Dict[str, Any]]:
        now = datetime.now(timezone.utc)
        self._prune_expired(now)
        # Return newest first
        return sorted(self._in_memory_reports, key=lambda r: r["created_at"], reverse=True)

    def _prune_expired(self, current_time: datetime):
        self._in_memory_reports = [r for r in self._in_memory_reports if r["expires_at"] > current_time]

corroboration_engine = PassengerCorroborationEngine()
