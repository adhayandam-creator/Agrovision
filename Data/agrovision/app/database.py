from sqlalchemy.ext.asyncio import create_async_engine, AsyncSession, async_sessionmaker
from sqlalchemy.orm import declarative_base, sessionmaker
from sqlalchemy import create_engine
from app.config import DATABASE_URL, SYNC_DATABASE_URL, IS_POSTGRES, DB_SSL_REQUIRED

_ENGINE_KWARGS = {
    "echo": False,
    "future": True,
}
if IS_POSTGRES:
    _ENGINE_KWARGS["pool_pre_ping"] = True
    if DB_SSL_REQUIRED:
        _ENGINE_KWARGS["connect_args"] = {"ssl": "require"}

# Async engine for FastAPI endpoints
async_engine = create_async_engine(
    DATABASE_URL,
    **_ENGINE_KWARGS,
)

AsyncSessionLocal = async_sessionmaker(
    bind=async_engine,
    class_=AsyncSession,
    expire_on_commit=False
)

# Sync engine for setup/testing (guarded so Postgres deployments without sync driver never fail on import)
try:
    sync_engine = create_engine(
        SYNC_DATABASE_URL,
        connect_args={} if IS_POSTGRES else {"check_same_thread": False},
    )
    SyncSessionLocal = sessionmaker(
        bind=sync_engine,
        autocommit=False,
        autoflush=False,
    )
except Exception:
    sync_engine = None
    SyncSessionLocal = None

Base = declarative_base()

async def get_db():
    async with AsyncSessionLocal() as session:
        try:
            yield session
        finally:
            await session.close()

def _run_migrations(connection):
    import app.models.notification  # noqa: F401 Ensure notification tables exist on metadata
    import app.models.feedback  # noqa: F401 Ensure feedback table exists on metadata
    Base.metadata.create_all(connection)
    if connection.dialect.name != "sqlite":
        return
    cursor = connection.connection.cursor()
    cursor.execute("PRAGMA journal_mode=WAL")
    cursor.execute("PRAGMA foreign_keys=ON")
    cursor.execute("PRAGMA table_info(risk_assessments)")
    existing_cols = {row[1] for row in cursor.fetchall()}
    new_cols = [
        ("soil_n", "FLOAT"),
        ("soil_p", "FLOAT"),
        ("soil_k", "FLOAT"),
        ("soil_ph", "FLOAT"),
        ("soil_moisture", "FLOAT"),
    ]
    for col, col_type in new_cols:
        if col not in existing_cols:
            cursor.execute(f"ALTER TABLE risk_assessments ADD COLUMN {col} {col_type}")

    cursor.execute("PRAGMA table_info(farmers)")
    farmer_cols = {row[1] for row in cursor.fetchall()}
    farmer_new_cols = [
        ("email", "VARCHAR(255)"),
        ("firebase_uid", "VARCHAR(128)"),
        ("photo_url", "VARCHAR(512)"),
        ("auth_provider", "VARCHAR(32) DEFAULT 'phone'"),
        ("pin_hash", "VARCHAR(256)"),
        ("failed_login_attempts", "INTEGER DEFAULT 0"),
        ("locked_until", "DATETIME"),
        ("admin_locked", "BOOLEAN DEFAULT 0"),
        ("admin_lock_reason", "VARCHAR(256)"),
        ("admin_lock_reason_i18n", "TEXT"),
        ("onboarded", "BOOLEAN DEFAULT 0"),
        ("role", "VARCHAR(32) DEFAULT 'farmer'"),
        ("preferences_json", "TEXT"),
        ("version", "INTEGER DEFAULT 1"),
        ("updated_at", "DATETIME"),
        ("deleted_at", "DATETIME"),
    ]
    for col, col_type in farmer_new_cols:
        if col not in farmer_cols:
            cursor.execute(f"ALTER TABLE farmers ADD COLUMN {col} {col_type}")
            if col == "onboarded":
                cursor.execute("UPDATE farmers SET onboarded = 1 WHERE phone = '9876543210' OR (COALESCE(auth_provider, 'phone') != 'google' AND id IN (SELECT DISTINCT farmer_id FROM farms))")
            elif col == "version":
                cursor.execute("UPDATE farmers SET version = 1 WHERE version IS NULL")
            elif col == "role":
                cursor.execute("UPDATE farmers SET role = 'agronomist' WHERE phone = '9382657200'")
                cursor.execute("UPDATE farmers SET role = 'farmer' WHERE role IS NULL")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_farmers_email ON farmers (email)")
    cursor.execute("DROP INDEX IF EXISTS ix_farmers_firebase_uid")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_farmers_active_firebase_uid ON farmers (firebase_uid) WHERE firebase_uid IS NOT NULL AND deleted_at IS NULL")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_farmers_active_phone ON farmers (phone) WHERE phone IS NOT NULL AND deleted_at IS NULL")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_farmers_active_email ON farmers (lower(email)) WHERE email IS NOT NULL AND deleted_at IS NULL")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_farmers_deleted_at ON farmers (deleted_at)")

    cursor.execute("PRAGMA table_info(farms)")
    farm_cols = {row[1] for row in cursor.fetchall()}
    farm_new_cols = [
        ("state", "VARCHAR(80)"),
        ("district", "VARCHAR(80)"),
        ("acreage", "FLOAT DEFAULT 2.0"),
        ("sowing_date", "VARCHAR(32)"),
        ("version", "INTEGER DEFAULT 1"),
        ("updated_at", "DATETIME"),
        ("deleted_at", "DATETIME"),
    ]
    for col, col_type in farm_new_cols:
        if col not in farm_cols:
            cursor.execute(f"ALTER TABLE farms ADD COLUMN {col} {col_type}")
            if col == "version":
                cursor.execute("UPDATE farms SET version = 1 WHERE version IS NULL")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_farms_active_owner_name ON farms (farmer_id, lower(trim(farm_name))) WHERE deleted_at IS NULL")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_farms_owner_created_id ON farms (farmer_id, deleted_at, created_at DESC, id DESC)")

    cursor.execute("PRAGMA table_info(disease_reports)")
    rep_cols = {row[1] for row in cursor.fetchall()}
    for col, col_type in [("version", "INTEGER DEFAULT 1"), ("updated_at", "DATETIME"), ("deleted_at", "DATETIME")]:
        if col not in rep_cols:
            cursor.execute(f"ALTER TABLE disease_reports ADD COLUMN {col} {col_type}")
            if col == "version":
                cursor.execute("UPDATE disease_reports SET version = 1 WHERE version IS NULL")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_reports_owner_created_id ON disease_reports (farmer_id, deleted_at, created_at DESC, id DESC)")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_reports_crop_status ON disease_reports (crop_type, status)")

    cursor.execute("PRAGMA table_info(image_scans)")
    scan_cols = {row[1] for row in cursor.fetchall()}
    if "file_sha256" not in scan_cols:
        cursor.execute("ALTER TABLE image_scans ADD COLUMN file_sha256 VARCHAR(64)")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_image_scans_report_sha256 ON image_scans (report_id, file_sha256) WHERE file_sha256 IS NOT NULL")

    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_feedback_report_id ON farmer_feedback (report_id)")

    cursor.execute("PRAGMA table_info(notification_configs)")
    nc_cols = {row[1] for row in cursor.fetchall()}
    if "sender_phone" not in nc_cols:
        cursor.execute("ALTER TABLE notification_configs ADD COLUMN sender_phone VARCHAR(20) DEFAULT '9046249846'")
    if "channel_preferences_json" not in nc_cols:
        cursor.execute("ALTER TABLE notification_configs ADD COLUMN channel_preferences_json TEXT")
    if "version" not in nc_cols:
        cursor.execute("ALTER TABLE notification_configs ADD COLUMN version INTEGER DEFAULT 1")
        cursor.execute("UPDATE notification_configs SET version = 1 WHERE version IS NULL")

    # DB-level CHECK validation triggers (works uniformly on existing SQLite tables)
    cursor.execute("""
        CREATE TRIGGER IF NOT EXISTS trg_farms_validate_insert
        BEFORE INSERT ON farms
        FOR EACH ROW
        WHEN NEW.acreage IS NOT NULL AND (NEW.acreage <= 0 OR NEW.acreage > 100000)
          OR (NEW.latitude IS NOT NULL AND (NEW.latitude < -90 OR NEW.latitude > 90))
          OR (NEW.longitude IS NOT NULL AND (NEW.longitude < -180 OR NEW.longitude > 180))
          OR COALESCE(NEW.version, 1) < 1
          OR length(trim(COALESCE(NEW.farm_name, ''))) < 1
        BEGIN
            SELECT RAISE(ABORT, 'DB_CONSTRAINT_VIOLATION: Invalid farm field values');
        END;
    """)
    cursor.execute("""
        CREATE TRIGGER IF NOT EXISTS trg_farms_validate_update
        BEFORE UPDATE ON farms
        FOR EACH ROW
        WHEN NEW.acreage IS NOT NULL AND (NEW.acreage <= 0 OR NEW.acreage > 100000)
          OR (NEW.latitude IS NOT NULL AND (NEW.latitude < -90 OR NEW.latitude > 90))
          OR (NEW.longitude IS NOT NULL AND (NEW.longitude < -180 OR NEW.longitude > 180))
          OR COALESCE(NEW.version, 1) < 1
          OR length(trim(COALESCE(NEW.farm_name, ''))) < 1
        BEGIN
            SELECT RAISE(ABORT, 'DB_CONSTRAINT_VIOLATION: Invalid farm update values');
        END;
    """)

    # Append-only immutability triggers for data_audit_logs (updates always blocked; deletes blocked outside retention purge)
    cursor.execute("""
        CREATE TRIGGER IF NOT EXISTS trg_data_audit_logs_no_update
        BEFORE UPDATE ON data_audit_logs
        BEGIN
            SELECT RAISE(ABORT, 'AUDIT_APPEND_ONLY: data_audit_logs cannot be modified');
        END;
    """)
    cursor.execute("""
        CREATE TRIGGER IF NOT EXISTS trg_data_audit_logs_no_delete
        BEFORE DELETE ON data_audit_logs
        WHEN NOT EXISTS (SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = '_agro_purge_window')
        BEGIN
            SELECT RAISE(ABORT, 'AUDIT_APPEND_ONLY: data_audit_logs cannot be manually deleted');
        END;
    """)

async def init_db():
    async with async_engine.begin() as conn:
        await conn.run_sync(_run_migrations)
