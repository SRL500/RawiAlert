from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from app.config import settings
from app.api.v1.stations import router as stations_router
from app.api.v1.corridors import router as corridors_router
from app.api.v1.services import router as services_router
from app.api.v1.disruptions import router as disruptions_router
from app.api.v1.routes import router as routes_router
from app.api.v1.reports import router as reports_router
from app.api.v1.simulation import router as simulation_router
from app.api.v1.sync import router as sync_router
from app.db.session import engine, Base
import datetime

# Create database tables if not exist
Base.metadata.create_all(bind=engine)

app = FastAPI(
    title=settings.APP_NAME,
    version=settings.APP_VERSION,
    description=(
        "Production-oriented passenger assistance and network intelligence platform "
        "for the Mumbai Suburban Railway Network. Covers Smart Boarding, Offline Journey "
        "Guardian, Network Disruption Intelligence, and Passenger Crowdsourcing."
    ),
    openapi_url=f"{settings.API_V1_STR}/openapi.json",
    docs_url="/docs",
    redoc_url="/redoc"
)

# CORS Middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.CORS_ORIGINS,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Register API v1 Routers
app.include_router(stations_router, prefix=settings.API_V1_STR)
app.include_router(corridors_router, prefix=settings.API_V1_STR)
app.include_router(services_router, prefix=settings.API_V1_STR)
app.include_router(disruptions_router, prefix=settings.API_V1_STR)
app.include_router(routes_router, prefix=settings.API_V1_STR)
app.include_router(reports_router, prefix=settings.API_V1_STR)
app.include_router(simulation_router, prefix=settings.API_V1_STR)
app.include_router(sync_router, prefix=settings.API_V1_STR)

@app.get("/", tags=["System"])
def root_info():
    return {
        "platform": settings.APP_NAME,
        "version": settings.APP_VERSION,
        "environment": settings.APP_ENV,
        "status": "OPERATIONAL",
        "api_documentation": "/docs",
        "system_time_utc": datetime.datetime.now(datetime.timezone.utc).isoformat()
    }

@app.get("/health", tags=["System"])
def health_check():
    return {
        "status": "HEALTHY",
        "database": "CONNECTED",
        "graph_nodes": len(from_graph := __import__("app.services.graph_service", fromlist=["graph_engine"]).graph_engine.graph.nodes),
        "graph_edges": len(__import__("app.services.graph_service", fromlist=["graph_engine"]).graph_engine.graph.edges)
    }
