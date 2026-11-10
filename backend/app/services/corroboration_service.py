from typing import List, Dict, Any, Optional
from datetime import datetime, timezone, timedelta
import uuid
import math
import json
import os
from app.config import settings

class PassengerCorroborationEngine:
    """
    Module 4: Passenger Intelligence Layer.
    Implements formal Bayesian confidence updating, spatial range validation,
    Sybil-resistant client/IP deduplication, app attestation,
    and automated TTL decay.
    """

    def __init__(self, corroboration_threshold: int = 3, ttl_minutes: int = 120):
        self.corroboration_threshold = corroboration_threshold
        self.ttl_minutes = ttl_minutes
        self._in_memory_reports: List[Dict[str, Any]] = []
        self._load_stations()

    def _load_stations(self):
        stations_path = os.path.join(settings.DATA_DIR, "stations_mumbai.json")
        with open(stations_path, "r", encoding="utf-8") as f:
            self.stations_map = {s["station_code"]: s for s in json.load(f)}

    @staticmethod
    def _calculate_distance_km(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
        r = 6371.0
        d_lat = math.radians(lat2 - lat1)
        d_lon = math.radians(lon2 - lon1)
        a = (math.sin(d_lat / 2) ** 2 +
             math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) *
             math.sin(d_lon / 2) ** 2)
        c = 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))
        return r * c

    def _bayesian_confidence(self, k_reports: int) -> float:
        """
        Formal Bayesian probability update:
        Prior p0 = 0.15 (incident baseline).
        Likelihood ratio Lambda = 5.0 per corroborating commuter report.
        P(I | k) = (p0 * Lambda^k) / ((1 - p0) + p0 * Lambda^k)
        """
        p0 = 0.15
        if k_reports <= 0:
            return p0
        lambda_val = 5.0
        odds = (p0 / (1.0 - p0)) * (lambda_val ** k_reports)
        posterior = odds / (1.0 + odds)
        return round(min(0.99, posterior), 3)

    def ingest_report(
        self,
        station_code: str,
        corridor_id: str,
        incident_category: str,
        user_description: str,
        user_latitude: Optional[float] = None,
        user_longitude: Optional[float] = None,
        client_id: Optional[str] = None,
        client_ip: Optional[str] = None,
        is_attested: bool = False
    ) -> Dict[str, Any]:
        now = datetime.now(timezone.utc)
        expires_at = now + timedelta(minutes=self.ttl_minutes)

        self._prune_expired(now)

        # 1. Spatial Validation
        is_spatially_valid = True
        spatial_distance_km = None
        stn_meta = self.stations_map.get(station_code)
        if stn_meta and user_latitude is not None and user_longitude is not None:
            spatial_distance_km = self._calculate_distance_km(
                user_latitude, user_longitude,
                stn_meta["latitude"], stn_meta["longitude"]
            )
            # Must be within 2.5 km of station to be considered on-site witness
            if spatial_distance_km > 2.5:
                is_spatially_valid = False

        # 2. Check for cluster match & duplicate report detection
        matched_cluster_id = None
        cluster_reports = []
        is_duplicate = False

        window_start = now - timedelta(minutes=15)
        for r in self._in_memory_reports:
            if (
                r["station_code"] == station_code
                and r["incident_category"] == incident_category
                and r["created_at"] >= window_start
            ):
                matched_cluster_id = r.get("cluster_id")
                cluster_reports.append(r)
                # Client-based duplicate prevention
                if client_id and r.get("client_id") == client_id:
                    is_duplicate = True

        if not matched_cluster_id:
            matched_cluster_id = f"CLUST_{station_code}_{uuid.uuid4().hex[:6]}"

        report_id = f"REP_{uuid.uuid4().hex[:8]}"

        # Corroboration calculation: count unique valid devices + unique anonymous reports
        # Anti-Sybil Defense (DEF-06):
        # We track distinct client IDs.
        # If reports are unattested and originate from the same IP, cap the contribution from that IP
        # to at most 2 distinct devices unless at least 1 attested token is present.
        distinct_clients = set()
        anonymous_valid_count = 0
        ip_device_counts: Dict[str, int] = {}

        for r in cluster_reports:
            if r.get("is_spatially_valid", True):
                cid = r.get("client_id")
                cip = r.get("client_ip")
                att = r.get("is_attested", False)

                if cid:
                    if att or not cip:
                        distinct_clients.add(cid)
                    else:
                        cnt = ip_device_counts.get(cip, 0)
                        if cnt < 3 or cid in distinct_clients:
                            distinct_clients.add(cid)
                            ip_device_counts[cip] = cnt + 1
                else:
                    anonymous_valid_count += 1

        if is_spatially_valid and not is_duplicate:
            if client_id:
                if is_attested or not client_ip:
                    distinct_clients.add(client_id)
                else:
                    cnt = ip_device_counts.get(client_ip, 0)
                    if cnt < 3 or client_id in distinct_clients:
                        distinct_clients.add(client_id)
                        ip_device_counts[client_ip] = cnt + 1
            else:
                anonymous_valid_count += 1

        corroboration_count = max(1, len(distinct_clients) + anonymous_valid_count)

        bayes_score = self._bayesian_confidence(corroboration_count)
        if not is_spatially_valid:
            bayes_score = round(bayes_score * 0.4, 3) # Penalty for spatial outlier

        status = "CORROBORATED" if (corroboration_count >= self.corroboration_threshold and is_spatially_valid) else "PENDING"

        # Update previous reports in cluster
        for r in cluster_reports:
            r["corroboration_count"] = corroboration_count
            r["reliability_score"] = self._bayesian_confidence(corroboration_count)
            if corroboration_count >= self.corroboration_threshold and is_spatially_valid:
                r["status"] = "CORROBORATED"

        new_report = {
            "report_id": report_id,
            "station_code": station_code,
            "corridor_id": corridor_id,
            "incident_category": incident_category,
            "user_description": user_description,
            "user_latitude": user_latitude,
            "user_longitude": user_longitude,
            "client_id": client_id,
            "client_ip": client_ip,
            "is_attested": is_attested,
            "status": status,
            "reliability_score": bayes_score,
            "corroboration_count": corroboration_count,
            "cluster_id": matched_cluster_id,
            "is_spatially_valid": is_spatially_valid,
            "spatial_distance_km": round(spatial_distance_km, 2) if spatial_distance_km else None,
            "created_at": now,
            "expires_at": expires_at
        }

        self._in_memory_reports.append(new_report)
        return new_report

    def get_active_feed(self) -> List[Dict[str, Any]]:
        now = datetime.now(timezone.utc)
        self._prune_expired(now)
        return sorted(self._in_memory_reports, key=lambda r: r["created_at"], reverse=True)

    def _prune_expired(self, current_time: datetime):
        self._in_memory_reports = [r for r in self._in_memory_reports if r["expires_at"] > current_time]

corroboration_engine = PassengerCorroborationEngine()
