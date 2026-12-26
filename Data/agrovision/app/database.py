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
    Base.metadata.create_all(connection)
    if connection.dialect.name != "sqlite":
        return
    cursor = connection.connection.cursor()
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
    ]
    for col, col_type in farmer_new_cols:
        if col not in farmer_cols:
            cursor.execute(f"ALTER TABLE farmers ADD COLUMN {col} {col_type}")
            if col == "onboarded":
                cursor.execute("UPDATE farmers SET onboarded = 1 WHERE phone = '9876543210' OR (COALESCE(auth_provider, 'phone') != 'google' AND id IN (SELECT DISTINCT farmer_id FROM farms))")
    cursor.execute("CREATE INDEX IF NOT EXISTS ix_farmers_email ON farmers (email)")
    cursor.execute("CREATE UNIQUE INDEX IF NOT EXISTS ix_farmers_firebase_uid ON farmers (firebase_uid)")

    cursor.execute("PRAGMA table_info(farms)")
    farm_cols = {row[1] for row in cursor.fetchall()}
    farm_new_cols = [
        ("state", "VARCHAR(80)"),
        ("district", "VARCHAR(80)"),
        ("acreage", "FLOAT DEFAULT 2.0"),
        ("sowing_date", "VARCHAR(32)"),
    ]
    for col, col_type in farm_new_cols:
        if col not in farm_cols:
            cursor.execute(f"ALTER TABLE farms ADD COLUMN {col} {col_type}")

    cursor.execute("PRAGMA table_info(notification_configs)")
    nc_cols = {row[1] for row in cursor.fetchall()}
    if "sender_phone" not in nc_cols:
        cursor.execute("ALTER TABLE notification_configs ADD COLUMN sender_phone VARCHAR(20) DEFAULT '9046249846'")

async def init_db():
    async with async_engine.begin() as conn:
        await conn.run_sync(_run_migrations)
