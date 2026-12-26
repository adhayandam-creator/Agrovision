import csv
import json
import logging
import os
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional

from sqlalchemy import text
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import AGROVISION_DIR, DATA_ROOT, DB_PATH, IS_POSTGRES, PREDICTIONS_DIR

logger = logging.getLogger("agrovision.db_catalog")

CLASSIFICATIONS_PATH = PREDICTIONS_DIR / "db_classifications.json"

ALLOWED_DOMAINS = [
    "User & Auth",
    "Farm & Telemetry",
    "Vision AI & Pathology",
    "Agronomic Reference",
    "Messaging & Scheduler",
    "Security & Audit",
    "ML Datasets",
]

ALLOWED_SENSITIVITY_TIERS = [
    "Secret (Admin / Auth Key)",
    "Restricted (PII / Auth)",
    "Confidential (Config / Keys)",
    "Security / Audit",
    "Operational",
    "Public Reference",
]

# Built-in taxonomy & human-readable labels for SQLite/PostgreSQL tables
_SQL_TABLE_DEFAULTS: Dict[str, Dict[str, Any]] = {
    "farmers": {
        "label": "Farmer Identity & Auth Profiles",
        "domain": "User & Auth",
        "sensitivity": "Restricted (PII / Auth)",
        "description": "Registered farmer accounts, +91 phone numbers, Google UIDs, PBKDF2 PIN hashes, and admin lock status.",
        "tags": ["identity", "auth", "pii", "core"],
    },
    "phone_otp_challenges": {
        "label": "WhatsApp OTP Verification Challenges",
        "domain": "User & Auth",
        "sensitivity": "Restricted (PII / Auth)",
        "description": "Short-lived hashed 6-digit OTP challenges for mobile login, signup, and PIN reset.",
        "tags": ["otp", "verification", "ephemeral"],
    },
    "farmer_unblock_requests": {
        "label": "Locked Account Voice Appeals",
        "domain": "User & Auth",
        "sensitivity": "Restricted (PII / Auth)",
        "description": "Farmer-submitted unblock requests linking multilingual notes and private voice appeal recordings.",
        "tags": ["appeals", "voice", "moderation"],
    },
    "farms": {
        "label": "Registered Farm Parcels & Crops",
        "domain": "Farm & Telemetry",
        "sensitivity": "Operational",
        "description": "GPS-located farmer plots, acreage, district/state, soil types, active crop, and sowing dates.",
        "tags": ["gis", "parcels", "crops", "core"],
    },
    "sensor_nodes": {
        "label": "Legacy IoT Prototype Node Registry",
        "domain": "Farm & Telemetry",
        "sensitivity": "Operational",
        "description": "Retired prototype ESP32 hardware sensor node keys (inactive / 0 active rows).",
        "tags": ["legacy", "iot", "inactive"],
    },
    "sensor_readings": {
        "label": "Legacy IoT Telemetry Readings",
        "domain": "Farm & Telemetry",
        "sensitivity": "Operational",
        "description": "Retired hardware microclimate & NPK sensor time-series schema (inactive / 0 active rows).",
        "tags": ["legacy", "telemetry", "inactive"],
    },
    "disease_reports": {
        "label": "Crop Diagnostic Cases",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "Master diagnostic case records tying farmer, parcel coordinates, crop stage, symptoms, and status.",
        "tags": ["diagnosis", "pathology", "core"],
    },
    "image_scans": {
        "label": "Specimen Image Upload Index",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "Uploaded leaf/pest specimen file paths and original filenames linked to diagnostic reports.",
        "tags": ["images", "vision-ai", "uploads"],
    },
    "predictions": {
        "label": "Vision AI Pathology Predictions",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "54-class EfficientNetV2B0 primary classification, confidence score, severity, and class probability distribution.",
        "tags": ["inference", "ml-output", "pathology"],
    },
    "risk_assessments": {
        "label": "Microclimate SGI & Soil Risk Scores",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "Weather-driven Spore Germination Index (SGI), NPK/pH/moisture snapshots, and contributing risk factors.",
        "tags": ["epidemiology", "sgi", "soil"],
    },
    "advisories": {
        "label": "Multimodal Treatment & Spray Advisories",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "Generated organic/chemical control protocols, dosage, spray windows, and harvest safety intervals (PHI).",
        "tags": ["advisory", "treatment", "ipm"],
    },
    "farmer_feedback": {
        "label": "Post-Treatment Outcome Feedback",
        "domain": "Vision AI & Pathology",
        "sensitivity": "Operational",
        "description": "Verified field outcome loops and follow-up comments submitted by farmers after applying advisories.",
        "tags": ["feedback", "ground-truth", "qa"],
    },
    "notification_configs": {
        "label": "WhatsApp & SMS Channel Preferences",
        "domain": "Messaging & Scheduler",
        "sensitivity": "Confidential (Config / Keys)",
        "description": "Per-farmer sender/recipient numbers, WhatsApp/SMS provider preferences, and optional gateway tokens.",
        "tags": ["config", "messaging", "channels"],
    },
    "notification_logs": {
        "label": "Inbound & Outbound Messaging Ledger",
        "domain": "Messaging & Scheduler",
        "sensitivity": "Restricted (PII / Auth)",
        "description": "Audit ledger of dispatched WhatsApp OTPs, hourly advisories, and inbound farmer replies.",
        "tags": ["whatsapp", "sms", "ledger"],
    },
    "sms_notifications": {
        "label": "Legacy SMS Dispatch Ledger",
        "domain": "Messaging & Scheduler",
        "sensitivity": "Restricted (PII / Auth)",
        "description": "Historical diagnostic SMS delivery log records.",
        "tags": ["sms", "legacy", "ledger"],
    },
    "admin_mfa_challenges": {
        "label": "Admin Vault MFA OTP Challenges",
        "domain": "Security & Audit",
        "sensitivity": "Secret (Admin / Auth Key)",
        "description": "Hashed out-of-band WhatsApp 2FA codes bound to Stage-1 admin token JTIs.",
        "tags": ["admin", "mfa", "security"],
    },
    "admin_audit_logs": {
        "label": "Immutable Admin Security Audit Trail",
        "domain": "Security & Audit",
        "sensitivity": "Security / Audit",
        "description": "Chronological trail of Vault unlock attempts, lockouts, farmer locks, appeal resolutions, and deletions.",
        "tags": ["audit", "compliance", "security"],
    },
}

# Agronomic & Reference files under Data/
_DATA_FILE_DEFAULTS: Dict[str, Dict[str, Any]] = {
    "crop.csv": {
        "label": "104-Crop Optimal Climate & Soil NPK Matrix",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Master training & agronomic target dataset covering ideal N, P, K, temperature, humidity, pH, and rainfall across 104 Indian crops.",
        "tags": ["104-crops", "npk", "reference"],
    },
    "environmental_thresholds_3.csv": {
        "label": "Crop Environmental Thresholds & Bounds",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Min/max thermal, moisture, and humidity envelopes used for anomaly and stress evaluation.",
        "tags": ["thresholds", "climate", "reference"],
    },
    "gis_telemetry_2.csv": {
        "label": "Regional GIS Microclimate Baseline",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Geospatial district telemetry grid feeding the regional surveillance heatmap and contagion buffers.",
        "tags": ["gis", "telemetry", "baseline"],
    },
    "soil profile.csv": {
        "label": "Regional Soil Classification Profiles",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "District-level alluvial, black cotton, red laterite, and loamy soil baselines.",
        "tags": ["soil", "gis", "reference"],
    },
    "water table.csv": {
        "label": "Regional Groundwater Depth Reference",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Regional water table depth benchmarks for irrigation advisory modeling.",
        "tags": ["hydrology", "irrigation", "reference"],
    },
    "market trends.csv": {
        "label": "Historical MSP & Commodity Reference",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Baseline Minimum Support Prices and mandi trend anchors across registered commodities.",
        "tags": ["mandi", "msp", "economics"],
    },
    "hu.csv": {
        "label": "Relative Humidity Lookup Table",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Baseline humidity distributions by agricultural zone and crop season.",
        "tags": ["climate", "humidity"],
    },
    "ph.csv": {
        "label": "Soil pH Suitability Table",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Crop-wise optimal soil pH tolerance windows.",
        "tags": ["soil", "ph"],
    },
    "rain.csv": {
        "label": "Seasonal Rainfall Lookup Table",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Kharif, Rabi, and Zaid precipitation benchmarks across crop classes.",
        "tags": ["climate", "rainfall"],
    },
    "temp.csv": {
        "label": "Crop Temperature Envelope Table",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Cardinal min/optimum/max air temperatures per crop.",
        "tags": ["climate", "temperature"],
    },
    "Crop disease.xlsx": {
        "label": "Crop Pathology & Threat Reference",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Mapped host-pathogen relationships, primary threats, and symptom keys.",
        "tags": ["pathology", "reference", "excel"],
    },
    "Crop priority.xlsx": {
        "label": "Crop Vulnerability & Priority Tiers",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Crop surveillance criticality and regional priority matrix.",
        "tags": ["priority", "surveillance", "excel"],
    },
    "Fertiliser.xlsx": {
        "label": "NPK Fertiliser Dosing Schedules",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Basal, top-dressing, and split NPK dosage recommendations across 104 crops.",
        "tags": ["fertiliser", "npk", "excel"],
    },
    "Flora Fauna.xlsx": {
        "label": "Agricultural Flora & Pest Ecology",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Beneficial insect, vector, and crop ecology reference table.",
        "tags": ["ecology", "pests", "excel"],
    },
    "Micronutrients.xlsx": {
        "label": "Micronutrient Deficiency Protocols",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Zinc, Boron, Iron, and Sulphur corrective foliar regimens.",
        "tags": ["micronutrients", "soil", "excel"],
    },
    "agrochemicals.xlsx": {
        "label": "Registered Agrochemical Formulations",
        "domain": "Agronomic Reference",
        "sensitivity": "Public Reference",
        "description": "Approved bio-fungicides, chemical actives, dilution ratios, and safety intervals.",
        "tags": ["agrochemicals", "treatment", "excel"],
    },
    "model_classes.json": {
        "label": "54-Class Canonical Vision AI Label Map",
        "domain": "ML Datasets",
        "sensitivity": "Public Reference",
        "description": "Ordered index-to-class mapping loaded by EfficientNetV2B0 inference engine.",
        "tags": ["vision-ai", "labels", "54-classes"],
    },
    "dataset_v3_manifest.json": {
        "label": "Vision v3 Dataset Split Manifest",
        "domain": "ML Datasets",
        "sensitivity": "Public Reference",
        "description": "Authoritative train/val/test split breakdown (17,527 images across 54 classes).",
        "tags": ["manifest", "dataset-v3", "splits"],
    },
    "vision_v3_eval.json": {
        "label": "EfficientNetV2B0 Held-Out Evaluation Report",
        "domain": "ML Datasets",
        "sensitivity": "Public Reference",
        "description": "Per-class precision/recall/F1 and Top-1/Top-3 metrics on 2,112 held-out test specimens.",
        "tags": ["evaluation", "metrics", "benchmark"],
    },
    "pest_vision_model.keras": {
        "label": "Active Production Vision AI Weights",
        "domain": "ML Datasets",
        "sensitivity": "Operational",
        "description": "Deployed 54-class EfficientNetV2B0 Keras model loaded by FastAPI inference router.",
        "tags": ["keras", "production-model", "weights"],
    },
    "pest_vision_v3_best.keras": {
        "label": "Vision v3 Best Training Checkpoint",
        "domain": "ML Datasets",
        "sensitivity": "Operational",
        "description": "Best validation-loss checkpoint generated by train_vision_v3.py.",
        "tags": ["keras", "checkpoint", "weights"],
    },
}


def load_custom_classifications() -> Dict[str, Dict[str, Any]]:
    if not CLASSIFICATIONS_PATH.exists():
        return {}
    try:
        data = json.loads(CLASSIFICATIONS_PATH.read_text(encoding="utf-8"))
        return data if isinstance(data, dict) else {}
    except Exception as exc:
        logger.warning(f"Failed to read custom DB classifications: {exc}")
        return {}


def save_custom_classifications(data: Dict[str, Dict[str, Any]]) -> None:
    CLASSIFICATIONS_PATH.parent.mkdir(parents=True, exist_ok=True)
    tmp = CLASSIFICATIONS_PATH.with_suffix(".tmp")
    tmp.write_text(json.dumps(data, indent=2), encoding="utf-8")
    os.replace(tmp, CLASSIFICATIONS_PATH)


def _count_csv_rows_and_cols(path: Path) -> tuple[Optional[int], List[str]]:
    try:
        with path.open("r", encoding="utf-8", errors="replace", newline="") as fh:
            reader = csv.reader(fh)
            headers = next(reader, [])
            row_count = sum(1 for _ in reader)
            return row_count, [h.strip() for h in headers if h.strip()]
    except Exception:
        return None, []


def _scan_dir_shallow(path: Path) -> tuple[int, int]:
    """Fast 1-level file/subdir summary for large ML corpora without walking 80k+ files per request."""
    if not path.exists() or not path.is_dir():
        return 0, 0
    item_count = 0
    immediate_bytes = 0
    try:
        with os.scandir(path) as it:
            for entry in it:
                item_count += 1
                if entry.is_file(follow_symlinks=False):
                    try:
                        immediate_bytes += entry.stat().st_size
                    except OSError:
                        pass
    except OSError:
        pass
    return item_count, immediate_bytes


def _scan_dir_small(path: Path, max_entries: int = 2500) -> tuple[int, int]:
    """Exact recursive count & byte size for small operational/secret directories."""
    if not path.exists() or not path.is_dir():
        return 0, 0
    files = 0
    total_bytes = 0
    try:
        for dp, _, filenames in os.walk(path):
            for fn in filenames:
                files += 1
                try:
                    total_bytes += os.path.getsize(os.path.join(dp, fn))
                except OSError:
                    pass
                if files >= max_entries:
                    return files, total_bytes
    except OSError:
        pass
    return files, total_bytes


def _apply_override(entry: Dict[str, Any], overrides: Dict[str, Dict[str, Any]]) -> Dict[str, Any]:
    ov = overrides.get(entry["id"])
    if not ov:
        entry["is_customized"] = False
        return entry
    merged = dict(entry)
    if ov.get("label"):
        merged["label"] = ov["label"]
    if ov.get("domain"):
        merged["domain"] = ov["domain"]
    if ov.get("sensitivity"):
        merged["sensitivity"] = ov["sensitivity"]
    if "tags" in ov and isinstance(ov["tags"], list):
        merged["tags"] = ov["tags"]
    if "description" in ov and ov["description"] is not None:
        merged["description"] = ov["description"]
    merged["updated_at"] = ov.get("updated_at")
    merged["updated_by"] = ov.get("updated_by")
    merged["is_customized"] = True
    return merged


async def build_database_catalog(db: AsyncSession) -> Dict[str, Any]:
    overrides = load_custom_classifications()
    items: List[Dict[str, Any]] = []

    # 1. Inspect Relational Database Tables (SQLite or PostgreSQL)
    engine_label = "PostgreSQL" if IS_POSTGRES else f"SQLite ({DB_PATH.name})"
    db_file_size = DB_PATH.stat().st_size if (not IS_POSTGRES and DB_PATH.exists()) else None
    table_names: List[str] = []
    if IS_POSTGRES:
        res = await db.execute(
            text("SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY tablename")
        )
        table_names = [r[0] for r in res.fetchall()]
    else:
        res = await db.execute(
            text("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
        )
        table_names = [r[0] for r in res.fetchall()]

    for tname in table_names:
        if not tname.replace("_", "").isalnum():
            continue
        cnt_res = await db.execute(text(f'SELECT COUNT(*) FROM "{tname}"'))
        row_count = int(cnt_res.scalar() or 0)
        if IS_POSTGRES:
            col_res = await db.execute(
                text(
                    "SELECT column_name FROM information_schema.columns "
                    "WHERE table_schema='public' AND table_name=:t ORDER BY ordinal_position"
                ),
                {"t": tname},
            )
            cols = [r[0] for r in col_res.fetchall()]
        else:
            col_res = await db.execute(text(f'PRAGMA table_info("{tname}")'))
            cols = [r[1] for r in col_res.fetchall()]

        meta = _SQL_TABLE_DEFAULTS.get(tname, {})
        entry = {
            "id": f"sql:{tname}",
            "name": tname,
            "label": meta.get("label") or tname.replace("_", " ").title(),
            "storage_kind": "PostgreSQL Table" if IS_POSTGRES else "SQLite Table",
            "domain": meta.get("domain") or "Farm & Telemetry",
            "sensitivity": meta.get("sensitivity") or "Operational",
            "description": meta.get("description") or f"Relational database table `{tname}`.",
            "tags": list(meta.get("tags") or ["sql", "table"]),
            "location": engine_label,
            "row_count": row_count,
            "column_count": len(cols),
            "columns": cols,
            "size_bytes": None,
            "exists": True,
        }
        items.append(_apply_override(entry, overrides))

    # 2. Inspect Tabular Reference & ML Artifact Files under Data/
    if DATA_ROOT.exists():
        candidate_names = list(_DATA_FILE_DEFAULTS.keys())
        for p in sorted(DATA_ROOT.iterdir()):
            if p.is_file() and p.suffix.lower() in {".csv", ".xlsx", ".json", ".keras"}:
                if p.name not in _DATA_FILE_DEFAULTS:
                    candidate_names.append(p.name)

        for fname in candidate_names:
            fpath = DATA_ROOT / fname
            if not fpath.exists():
                continue
            ext = fpath.suffix.lower()
            meta = _DATA_FILE_DEFAULTS.get(fname, {})
            if ext == ".csv":
                storage_kind = "CSV Reference"
                row_count, cols = _count_csv_rows_and_cols(fpath)
                default_domain = "Agronomic Reference"
                default_sens = "Public Reference"
            elif ext == ".xlsx":
                storage_kind = "Excel Reference"
                row_count, cols = None, []
                default_domain = "Agronomic Reference"
                default_sens = "Public Reference"
            elif ext == ".keras":
                storage_kind = "Keras Model"
                row_count, cols = None, []
                default_domain = "ML Datasets"
                default_sens = "Operational"
            else:
                storage_kind = "JSON Catalog / Eval"
                row_count, cols = None, []
                default_domain = "ML Datasets"
                default_sens = "Public Reference"

            entry = {
                "id": f"data:{fname}",
                "name": fname,
                "label": meta.get("label") or fname,
                "storage_kind": storage_kind,
                "domain": meta.get("domain") or default_domain,
                "sensitivity": meta.get("sensitivity") or default_sens,
                "description": meta.get("description") or f"Data asset under Data/{fname}.",
                "tags": list(meta.get("tags") or [ext.lstrip(".")]),
                "location": f"Data/{fname}",
                "row_count": row_count,
                "column_count": len(cols) if cols else None,
                "columns": cols[:24],
                "size_bytes": fpath.stat().st_size,
                "exists": True,
            }
            items.append(_apply_override(entry, overrides))

    # 3. Runtime JSON Stores, Security Vault Secrets & Bridge Auth Store
    wa_auth_dir = AGROVISION_DIR.parent.parent / "whatsapp_bridge" / "auth_info"
    wa_files, wa_bytes = _scan_dir_small(wa_auth_dir)
    appeals_dir = PREDICTIONS_DIR / "private_appeals"
    appeal_files, appeal_bytes = _scan_dir_small(appeals_dir)

    runtime_specs: List[Dict[str, Any]] = [
        {
            "id": "runtime:daily_predictions.json",
            "name": "daily_predictions.json",
            "path": PREDICTIONS_DIR / "daily_predictions.json",
            "label": "Daily Autonomous Telemetry & SGI Store",
            "storage_kind": "Runtime JSON Store",
            "domain": "Farm & Telemetry",
            "sensitivity": "Operational",
            "description": "Hourly-synced parcel weather, phenology progress, and fungal sporulation SGI state.",
            "tags": ["json", "live-sync", "predictions"],
            "location": "Data/agrovision/data/daily_predictions.json",
        },
        {
            "id": "runtime:live_market_prices.json",
            "name": "live_market_prices.json",
            "path": PREDICTIONS_DIR / "live_market_prices.json",
            "label": "Live Mandi Commodity Spot Cache",
            "storage_kind": "Runtime JSON Store",
            "domain": "Agronomic Reference",
            "sensitivity": "Operational",
            "description": "Cached real-time commodity spot quotes and Government MSP comparisons.",
            "tags": ["json", "mandi", "market"],
            "location": "Data/agrovision/data/live_market_prices.json",
        },
        {
            "id": "runtime:daily_notifications_state.json",
            "name": "daily_notifications_state.json",
            "path": PREDICTIONS_DIR / "daily_notifications_state.json",
            "label": "Hourly Briefing Scheduler State",
            "storage_kind": "Runtime JSON Store",
            "domain": "Messaging & Scheduler",
            "sensitivity": "Operational",
            "description": "Tracks the active IST hour window and completed automated WhatsApp alerts.",
            "tags": ["json", "scheduler", "whatsapp"],
            "location": "Data/agrovision/data/daily_notifications_state.json",
        },
        {
            "id": "store:private_appeals",
            "name": "private_appeals/",
            "path": appeals_dir,
            "is_dir": True,
            "dir_files": appeal_files,
            "dir_bytes": appeal_bytes,
            "label": "Locked Farmer Voice Appeals Media Vault",
            "storage_kind": "Media File Store",
            "domain": "User & Auth",
            "sensitivity": "Restricted (PII / Auth)",
            "description": "Private non-public audio recordings (.webm/.ogg) uploaded by locked farmers; streamed only through Admin Vault.",
            "tags": ["audio", "private", "appeals"],
            "location": "Data/agrovision/data/private_appeals/",
        },
        {
            "id": "secret:.admin_vault.json",
            "name": ".admin_vault.json",
            "path": PREDICTIONS_DIR / ".admin_vault.json",
            "label": "Stealth Admin Vault Credential Registry",
            "storage_kind": "Security Secret Store",
            "domain": "Security & Audit",
            "sensitivity": "Secret (Admin / Auth Key)",
            "description": "Hashed Gate Key, Master Passphrase PBKDF2 digest, allowlisted admin contacts, and active session JTIs.",
            "tags": ["secret", "vault", "mfa"],
            "location": "Data/agrovision/data/.admin_vault.json",
        },
        {
            "id": "secret:.admin_secret",
            "name": ".admin_secret",
            "path": PREDICTIONS_DIR / ".admin_secret",
            "label": "Admin Vault HMAC Token Signing Key",
            "storage_kind": "Cryptographic Key",
            "domain": "Security & Audit",
            "sensitivity": "Secret (Admin / Auth Key)",
            "description": "Isolated 384-bit signing key exclusively for Vault Stage-1 and Admin session bearer tokens.",
            "tags": ["hmac", "key", "admin"],
            "location": "Data/agrovision/data/.admin_secret",
        },
        {
            "id": "secret:.auth_secret",
            "name": ".auth_secret",
            "path": PREDICTIONS_DIR / ".auth_secret",
            "label": "Farmer Session HMAC Signing Key",
            "storage_kind": "Cryptographic Key",
            "domain": "User & Auth",
            "sensitivity": "Secret (Admin / Auth Key)",
            "description": "Signing secret for farmer account bearer session tokens.",
            "tags": ["hmac", "key", "farmer-auth"],
            "location": "Data/agrovision/data/.auth_secret",
        },
        {
            "id": "secret:whatsapp_auth_info",
            "name": "whatsapp_bridge/auth_info/",
            "path": wa_auth_dir,
            "is_dir": True,
            "dir_files": wa_files,
            "dir_bytes": wa_bytes,
            "label": "Baileys WhatsApp Multi-Device Session Store",
            "storage_kind": "Encrypted Session Store",
            "domain": "Messaging & Scheduler",
            "sensitivity": "Secret (Admin / Auth Key)",
            "description": "Signal-protocol session keys linking +91 9046249846 to the local Node.js WhatsApp bridge.",
            "tags": ["baileys", "whatsapp", "session-keys"],
            "location": "whatsapp_bridge/auth_info/",
        },
    ]

    for spec in runtime_specs:
        p: Path = spec["path"]
        exists = p.exists()
        if spec.get("is_dir"):
            row_count = spec.get("dir_files", 0)
            size_bytes = spec.get("dir_bytes", 0)
        else:
            row_count = None
            size_bytes = p.stat().st_size if exists and p.is_file() else 0
        entry = {
            "id": spec["id"],
            "name": spec["name"],
            "label": spec["label"],
            "storage_kind": spec["storage_kind"],
            "domain": spec["domain"],
            "sensitivity": spec["sensitivity"],
            "description": spec["description"],
            "tags": list(spec["tags"]),
            "location": spec["location"],
            "row_count": row_count,
            "column_count": None,
            "columns": [],
            "size_bytes": size_bytes if exists else 0,
            "exists": exists,
        }
        items.append(_apply_override(entry, overrides))

    # 4. Large Image Corpora under Data/ (shallow scan for instant Vault response)
    manifest_total = None
    manifest_classes = None
    manifest_path = DATA_ROOT / "dataset_v3_manifest.json"
    if manifest_path.exists():
        try:
            mf = json.loads(manifest_path.read_text(encoding="utf-8"))
            if isinstance(mf, dict):
                manifest_classes = len(mf.get("classes") or {}) or mf.get("num_classes")
                splits = mf.get("splits") or {}
                if isinstance(splits, dict) and splits:
                    manifest_total = sum(
                        sum(v.values()) if isinstance(v, dict) else int(v or 0)
                        for v in splits.values()
                    )
        except Exception:
            pass

    for dir_name, label, desc, tags in [
        (
            "dataset_v3",
            "Vision v3 Curated Training/Val/Test Corpus",
            "Primary 54-class image corpus used by train_vision_v3.py (17,527 specimens across train/val/test).",
            ["ml-corpus", "54-classes", "active"],
        ),
        (
            "dataset",
            "Legacy Multi-Source Crop Image Archive",
            "Initial combined field & benchmark plant pathology image repository.",
            ["ml-corpus", "archive", "images"],
        ),
        (
            "trusted_sources",
            "Raw Trusted Agronomic Dataset Archives",
            "Source archives, annotations, parquet & tree manifests ingested to build Vision v3.",
            ["raw-sources", "archives", "provenance"],
        ),
    ]:
        dpath = DATA_ROOT / dir_name
        exists = dpath.exists() and dpath.is_dir()
        top_items, _ = _scan_dir_shallow(dpath)
        entry = {
            "id": f"corpus:{dir_name}",
            "name": f"{dir_name}/",
            "label": label,
            "storage_kind": "Image Corpus Directory",
            "domain": "ML Datasets",
            "sensitivity": "Public Reference",
            "description": desc,
            "tags": list(tags),
            "location": f"Data/{dir_name}/",
            "row_count": manifest_total if (dir_name == "dataset_v3" and manifest_total) else top_items,
            "column_count": manifest_classes if (dir_name == "dataset_v3" and manifest_classes) else top_items,
            "columns": [],
            "size_bytes": None,
            "exists": exists,
            "count_unit": "images" if (dir_name == "dataset_v3" and manifest_total) else "folders/files",
        }
        items.append(_apply_override(entry, overrides))

    # Build summary aggregates by Domain and Sensitivity
    by_domain: Dict[str, int] = {}
    by_sensitivity: Dict[str, int] = {}
    customized_count = 0
    for it in items:
        by_domain[it["domain"]] = by_domain.get(it["domain"], 0) + 1
        by_sensitivity[it["sensitivity"]] = by_sensitivity.get(it["sensitivity"], 0) + 1
        if it.get("is_customized"):
            customized_count += 1

    return {
        "engine": engine_label,
        "db_file_size_bytes": db_file_size,
        "total_stores": len(items),
        "sql_table_count": len(table_names),
        "customized_count": customized_count,
        "domains": ALLOWED_DOMAINS,
        "sensitivity_tiers": ALLOWED_SENSITIVITY_TIERS,
        "summary_by_domain": by_domain,
        "summary_by_sensitivity": by_sensitivity,
        "items": items,
    }


def update_database_classification(
    item_id: str,
    *,
    actor_label: str,
    label: Optional[str] = None,
    domain: Optional[str] = None,
    sensitivity: Optional[str] = None,
    description: Optional[str] = None,
    tags: Optional[List[str]] = None,
    reset: bool = False,
) -> Dict[str, Any]:
    overrides = load_custom_classifications()
    if reset:
        overrides.pop(item_id, None)
        save_custom_classifications(overrides)
        return {"item_id": item_id, "reset": True}

    current = dict(overrides.get(item_id) or {})
    if label is not None and label.strip():
        current["label"] = label.strip()[:120]
    if domain is not None and domain.strip():
        current["domain"] = domain.strip()[:60]
    if sensitivity is not None and sensitivity.strip():
        current["sensitivity"] = sensitivity.strip()[:60]
    if description is not None:
        current["description"] = description.strip()[:300]
    if tags is not None:
        clean_tags = [str(t).strip().lower()[:32] for t in tags if str(t).strip()]
        # Preserve order, deduplicate
        seen = set()
        deduped = []
        for t in clean_tags:
            if t not in seen:
                seen.add(t)
                deduped.append(t)
        current["tags"] = deduped[:10]

    current["updated_at"] = datetime.now(timezone.utc).isoformat()
    current["updated_by"] = actor_label
    overrides[item_id] = current
    save_custom_classifications(overrides)
    return {"item_id": item_id, "override": current}
