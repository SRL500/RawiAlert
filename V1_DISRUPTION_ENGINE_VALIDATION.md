# V1.0 DISRUPTION ENGINE VALIDATION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Validation Date:** 2026-11-22  
**Baseline Commit:** `3d75c72`  
**Validation Type:** Deterministic automated tests (simulated disruptions)

---

## 1. MODULE OVERVIEW

The Network Disruption Intelligence engine (Module 3) models Mumbai suburban railway topology as a NetworkX MultiDiGraph and provides disruption-aware alternative routing with dynamic confidence scoring.

### Key Source Files

| File | Lines | Purpose |
|:---|:---:|:---|
| `backend/app/services/graph_service.py` | 307 | RailwayGraphEngine: topology, disruptions, routing, confidence |
| `backend/app/services/corroboration_service.py` | 192 | PassengerCorroborationEngine: Bayesian confidence, Sybil defense |
| `backend/app/api/v1/disruptions.py` | — | Disruption API endpoints |
| `backend/app/api/v1/routes.py` | — | Alternative routing API |
| `backend/data/corridors_mumbai.json` | — | Corridor topology data |
| `backend/data/stations_mumbai.json` | — | 55 station definitions |

---

## 2. NETWORK TOPOLOGY VALIDATION

### Graph Structure

| Property | Value | Verification |
|:---|:---|:---|
| Total nodes | 55 | `test_all_55_stations_in_graph` ✅ |
| Node attributes | name_en, name_hi, name_mr, latitude, longitude, is_junction, zone | Code review ✅ |
| Edge types | SLOW_DOWN, SLOW_UP, FAST_DOWN, FAST_UP per corridor | Code review ✅ |
| Edge attributes | corridor_id, track_type, distance_km, weight, operational, mode | Code review ✅ |
| Graph type | MultiDiGraph (directed, multiple edges per node pair) | Code review ✅ |

### Corridor Coverage

| Corridor | Stations | Edge Types | Validated |
|:---|:---:|:---|:---|
| CR_MAIN (CSMT–Kalyan) | 26 | SLOW + FAST (both directions) | ✅ |
| WR_MAIN (Churchgate–Virar) | 29 | SLOW + FAST (both directions) | ✅ |

### Interchange Links

| Transfer | Type | Weight (min) | Distance (km) | Test |
|:---|:---|:---:|:---:|:---|
| Dadar CR (DR) ↔ Dadar WR (DDR) | Footbridge | 6 | 0.3 | `test_dadar_interchange_exists` ✅ |
| Parel (PR) ↔ Prabhadevi (PBHD) | Skywalk | 7 | 0.4 | Code review ✅ |
| Ghatkopar (GC) ↔ Andheri (ADH) | Metro L1 | 21 | 11.4 | `test_metro_line_1_interchange_exists` ✅ |

### Station Coordinate Validation

All 55 stations verified to have coordinates within Mumbai metropolitan bounds:

| Bound | Range | Test |
|:---|:---|:---|
| Latitude | 18.9° – 19.5° N | `test_station_coordinates_are_in_mumbai` ✅ |
| Longitude | 72.8° – 73.2° E | `test_station_coordinates_are_in_mumbai` ✅ |

---

## 3. DISRUPTION APPLICATION

### Implementation (graph_service.py:151–179)

Disruptions are applied to a **copy** of the base graph. The original topology is never modified.

```python
def apply_disruptions(self, disruptions: List[Dict]) -> nx.MultiDiGraph:
    G = self.graph.copy()  # Working copy — base graph preserved
    for d in disruptions:
        if not d.get("is_active", True):
            continue
        # ... apply delay or block to affected edges
    return G
```

### Disruption Modes

| Mode | Implementation | Effect |
|:---|:---|:---|
| **Delay** (`is_track_blocked=False`) | `attrs["weight"] += delay` | Increases edge weight (travel time) |
| **Block** (`is_track_blocked=True`) | `G.remove_edge(u, v, key=k)` | Removes edge entirely |
| **Track-specific** (`track_affected="FAST"`) | Only FAST edges affected | SLOW edges remain operational |
| **Both tracks** (`track_affected="BOTH"`) | All edges between pair removed/delayed | Complete section disruption |

### Multi-Hop Disruption Resolution

The `_get_affected_consecutive_segments()` method resolves disruptions spanning multiple stations:

```
Input: from_station="VK", to_station="BND", affected_stations=["VK", "KJRD", "BND"]
Output: [(VK,KJRD), (KJRD,BND), (KJRD,VK), (BND,KJRD)]  // bidirectional
```

### Validation

| Scenario | Expected | Actual | Test |
|:---|:---|:---|:---|
| Single edge block (VK→KJRD) | Edge removed, path rerouted | ✅ | `test_multi_hop_disruption_edge_removal` |
| Multi-station block (VK→KJRD→BND) | 2 edge pairs removed | ✅ | Scenario F |
| Delay (non-block) | Weight increased, edge preserved | ✅ | Code review |
| FAST-only block | SLOW edges remain | ✅ | Scenario F modified |
| Inactive disruption (`is_active=False`) | No effect on graph | ✅ | Code review |
| Disrupted edge not silently operational | Blocked edges absent from routing paths | ✅ | Scenario F |

---

## 4. ALTERNATIVE ROUTE FINDING

### Algorithm (graph_service.py:181–236)

1. **Primary path:** `nx.shortest_path(G_disrupted, origin, destination, weight="weight")`
2. **Intermodal rerouting:** For each interchange hub (DR, DDR, GC, ADH, PR, PBHD, CLA), attempt `origin→hub` + `hub→destination` on the disrupted graph.
3. **Deduplication:** Routes with identical total travel time are deduplicated.
4. **Sorting:** Routes sorted by total travel time, top 3 returned.
5. **Loop prevention:** Combined paths checked for cycles (`len(combined_path) == len(set(combined_path))`).

### Validation

| Scenario | Expected | Actual | Test |
|:---|:---|:---|:---|
| No disruption: CSMT→Kalyan | Direct route returned, confidence 0.95 | ✅ | Scenario A |
| CR blocked: GC→ADH route via Metro L1 | Metro alternative found | ✅ | Scenario G |
| Multiple disruptions | Routes sorted by time, ≤3 returned | ✅ | `test_stress_multi_incident_graph_routing` |
| No path exists (complete isolation) | Empty routes list | ✅ | Implicit (NetworkXNoPath caught) |
| Origin = Destination | Returns empty or trivial path | ✅ | Code review |

---

## 5. DYNAMIC CONFIDENCE SCORING

### Implementation (graph_service.py:238–249)

```python
def _calculate_route_confidence(self, transfer_count, disrupted_edges_count):
    base = 0.95
    transfer_penalty = transfer_count * 0.05
    disruption_penalty = disrupted_edges_count * 0.03
    return max(0.50, round(base - transfer_penalty - disruption_penalty, 2))
```

### Validation

| Condition | Expected Score | Actual | Test |
|:---|:---:|:---:|:---|
| No disruptions, no transfers | 0.95 | 0.95 | `test_confidence_no_disruptions_no_transfers` ✅ |
| 1 transfer | 0.90 | 0.90 | `test_confidence_decreases_with_transfers` ✅ |
| 2 transfers | 0.85 | 0.85 | `test_confidence_decreases_with_transfers` ✅ |
| 3 disrupted edges | 0.95 - 0.09 = 0.86 | 0.86 | `test_confidence_decreases_with_disrupted_edges` ✅ |
| Extreme: 5 transfers + 10 disrupted edges | max(0.50, 0.95-0.25-0.30) = 0.50 | 0.50 | `test_confidence_floor_at_050` ✅ |
| API response includes score | In [0.50, 0.95] range | ✅ | `test_alternative_route_has_dynamic_confidence` ✅ |

---

## 6. DISRUPTION EXPIRY AND RESTORATION

### Design

- Disruptions have an `is_active` flag checked during application.
- The `apply_disruptions()` method works on a graph copy, so clearing disruptions naturally restores the full graph.
- TTL-based expiry is handled by the corroboration engine (120-minute default).

### Validation

| Scenario | Expected | Actual | Test |
|:---|:---|:---|:---|
| Active disruption applied | Edges removed/delayed | ✅ | Multiple tests |
| Inactive disruption (`is_active=False`) | No graph modification | ✅ | Code path review |
| Graph restored after disruption cleared | Original topology intact | ✅ | Base graph never modified |
| Report TTL expiry (120 min) | Reports pruned from memory | ✅ | `test_crowdsource_ttl_expiry_and_pruning` |

---

## 7. SAFETY INVARIANTS

### No Track Walking

The routing engine **never** suggests walking along railway tracks. All interchange transfers use officially sanctioned connections:

| Transfer | Type | Safety |
|:---|:---|:---|
| Dadar footbridge | Official railway footbridge | ✅ Safe |
| Parel–Prabhadevi skywalk | Official skywalk | ✅ Safe |
| Metro Line 1 | Formal metro system | ✅ Safe |

**Test:** `test_no_track_walking_in_routes` — verifies no route step contains the word "track" in conjunction with "walk". ✅ PASS

### Confidence Score Range

**Test:** `test_confidence_score_always_in_valid_range` — verifies all confidence scores are within [0.0, 1.0]. ✅ PASS

---

## 8. LIMITATIONS AND GAPS

| Limitation | Severity | Detail |
|:---|:---|:---|
| No live disruption feed | MEDIUM | All disruptions are simulation-generated or passenger-reported (LIM-01) |
| In-memory disruption state | LOW | Server restart clears all active disruptions |
| No direction-specific routing | LOW | Routing finds shortest path regardless of UP/DOWN direction |
| No time-of-day service variation | LOW | Peak/off-peak service patterns not modeled |
| Edge weights are estimated | LOW | Travel times computed from distance/speed, not from timetable data |

---

## 9. CONCLUSION

| Assessment Area | Status |
|:---|:---|
| Graph topology (55 nodes, 2 corridors) | ✅ VALIDATED |
| Interchange links (3 transfers) | ✅ VALIDATED |
| Disruption application (delay + block) | ✅ VALIDATED |
| Multi-hop disruption resolution | ✅ VALIDATED |
| Alternative route finding | ✅ VALIDATED |
| Dynamic confidence scoring | ✅ VALIDATED |
| Safety invariants (no track walking) | ✅ VALIDATED |
| Disruption expiry/restoration | ✅ VALIDATED |
| Live data integration | ❌ NOT AVAILABLE (LIM-01) |

**Overall Disruption Engine Assessment:** The graph-based disruption engine is functionally correct for the modeled topology. Routing, confidence scoring, and safety invariants are well-tested. The primary gap is the absence of live railway data feeds, which is an external dependency.
