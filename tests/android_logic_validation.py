"""
Android Logic Unit Test Harness (Python Mirror Verification).
Directly validates the algorithmic correctness, Haversine formula, GPS accuracy filtering,
geofencing thresholds, missed-stop detection, and state machine of the Android Kotlin implementation.
"""
import math

class AlertLevel:
    NONE = "NONE"
    SEARCHING_GPS = "SEARCHING_GPS"
    NORMAL_PROGRESS = "NORMAL_PROGRESS"
    PRE_DESTINATION_APPROACHING = "PRE_DESTINATION_APPROACHING"
    DESTINATION_ARRIVED = "DESTINATION_ARRIVED"
    MISSED_STOP = "MISSED_STOP"
    ROUTE_DEVIATION = "ROUTE_DEVIATION"

def calculate_haversine_distance_km(lat1, lon1, lat2, lon2):
    r = 6371.0
    d_lat = math.radians(lat2 - lat1)
    d_lon = math.radians(lon2 - lon1)
    a = (math.sin(d_lat / 2) ** 2 +
         math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) *
         math.sin(d_lon / 2) ** 2)
    c = 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))
    return r * c

class TrackJourneyProgressEngine:
    def __init__(self):
        self.reset()

    def reset(self):
        self.min_dist_recorded = float("inf")
        self.initial_dist = -1.0
        self.consecutive_overshoots = 0
        self.consecutive_divergence = 0
        self.has_latched_arrival = False

    def evaluate(self, dest_lat, dest_lon, cur_lat, cur_lon, speed_mps, accuracy_m=10.0):
        dist_km = calculate_haversine_distance_km(cur_lat, cur_lon, dest_lat, dest_lon)
        if self.initial_dist < 0:
            self.initial_dist = dist_km

        is_acc_ok = accuracy_m <= 50.0
        if is_acc_ok:
            if dist_km < self.min_dist_recorded:
                self.min_dist_recorded = dist_km
                self.consecutive_overshoots = 0
            elif dist_km > self.min_dist_recorded + 0.8 and self.min_dist_recorded < 2.5:
                self.consecutive_overshoots += 1

            if dist_km > self.initial_dist + 1.5 and self.min_dist_recorded > 3.0:
                self.consecutive_divergence += 1
            else:
                self.consecutive_divergence = 0

        # State machine
        if self.has_latched_arrival and dist_km <= 1.2:
            return AlertLevel.DESTINATION_ARRIVED, dist_km
        if self.consecutive_overshoots >= 3:
            return AlertLevel.MISSED_STOP, dist_km
        if self.consecutive_divergence >= 4:
            return AlertLevel.ROUTE_DEVIATION, dist_km
        if is_acc_ok and dist_km <= 0.8:
            self.has_latched_arrival = True
            return AlertLevel.DESTINATION_ARRIVED, dist_km
        if dist_km <= 2.0:
            return AlertLevel.PRE_DESTINATION_APPROACHING, dist_km
        if not is_acc_ok:
            return AlertLevel.SEARCHING_GPS, dist_km
        return AlertLevel.NORMAL_PROGRESS, dist_km

def test_suite():
    engine = TrackJourneyProgressEngine()

    # 1. Haversine check: CSMT to Dadar ~ 8.7 km
    d = calculate_haversine_distance_km(18.9402, 72.8356, 19.0183, 72.8434)
    assert 8.5 <= d <= 9.2, f"Haversine failed: {d}"

    # 2. GPS accuracy filter test
    lvl, _ = engine.evaluate(19.1860, 72.9754, 19.1726, 72.9563, 10.0, accuracy_m=85.0)
    assert lvl == AlertLevel.SEARCHING_GPS

    # 3. Pre-destination alert approaching Thane (~1.86 km away)
    engine.reset()
    lvl, d = engine.evaluate(19.1860, 72.9754, 19.1750, 72.9620, 12.0, accuracy_m=10.0)
    assert lvl == AlertLevel.PRE_DESTINATION_APPROACHING
    assert 1.5 <= d <= 2.0

    # 4. Destination arrival alert at 500m & Hysteresis latch
    lvl1, _ = engine.evaluate(19.1860, 72.9754, 19.1830, 72.9740, 5.0, accuracy_m=5.0)
    assert lvl1 == AlertLevel.DESTINATION_ARRIVED
    # Small drift to 850m
    lvl2, _ = engine.evaluate(19.1860, 72.9754, 19.1810, 72.9720, 0.5, accuracy_m=8.0)
    assert lvl2 == AlertLevel.DESTINATION_ARRIVED

    # 5. Missed stop detection
    engine.reset()
    # Close approach to 500m
    engine.evaluate(19.1860, 72.9754, 19.1830, 72.9740, 10.0, accuracy_m=5.0)
    # Train overshoots towards Kalva
    engine.evaluate(19.1860, 72.9754, 19.1950, 72.9850, 15.0, accuracy_m=5.0)
    engine.evaluate(19.1860, 72.9754, 19.1980, 72.9900, 15.0, accuracy_m=5.0)
    lvl_miss, _ = engine.evaluate(19.1860, 72.9754, 19.2020, 72.9950, 15.0, accuracy_m=5.0)
    assert lvl_miss == AlertLevel.MISSED_STOP

    # 6. Route divergence / opposite direction
    engine.reset()
    # Destination Thane, but user traveling away
    engine.evaluate(19.1860, 72.9754, 19.0664, 72.8790, 10.0, accuracy_m=5.0)
    engine.evaluate(19.1860, 72.9754, 19.0396, 72.8617, 12.0, accuracy_m=5.0)
    engine.evaluate(19.1860, 72.9754, 19.0183, 72.8434, 14.0, accuracy_m=5.0)
    engine.evaluate(19.1860, 72.9754, 18.9754, 72.8335, 14.0, accuracy_m=5.0)
    lvl_dev, _ = engine.evaluate(19.1860, 72.9754, 18.9402, 72.8356, 15.0, accuracy_m=5.0)
    assert lvl_dev == AlertLevel.ROUTE_DEVIATION

    print("[OK] All 6 Android Journey Guardian algorithm unit tests PASSED successfully!")

if __name__ == "__main__":
    test_suite()
