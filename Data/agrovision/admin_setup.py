"""
AGROVISION Private Admin Vault Bootstrap & Credential Rotation CLI.
Run directly on the owner's laptop:
    ..\\venv\\Scripts\\python.exe admin_setup.py
or non-interactively:
    ..\\venv\\Scripts\\python.exe admin_setup.py --init --email you@gmail.com --phone 9382657200
"""
import argparse
import getpass
import json
import secrets
import sys
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(BASE_DIR))

from app.config import DEFAULT_RECIPIENT_PHONE
from app.services.admin_security import (
    _ADMIN_VAULT_PATH,
    build_otpauth_uri,
    compute_totp,
    generate_totp_secret,
    hash_vault_secret,
    load_vault_config,
    save_vault_config,
)
import time


def _init_or_update(
    *,
    admin_id: str | None = None,
    gate_key: str | None = None,
    passphrase: str | None = None,
    phone: str | None = None,
    emails: list[str] | None = None,
    rotate_totp: bool = False,
    auto_generate: bool = False,
):
    existing = load_vault_config() or {}
    if _ADMIN_VAULT_PATH.exists() and not existing:
        try:
            existing = json.loads(_ADMIN_VAULT_PATH.read_text(encoding="utf-8"))
        except Exception:
            existing = {}

    cfg = dict(existing)
    cfg["admin_id"] = (admin_id or cfg.get("admin_id") or "admin_adhayan").strip()
    cfg["admin_phone"] = (phone or cfg.get("admin_phone") or DEFAULT_RECIPIENT_PHONE).strip()[-10:]

    if emails is not None:
        cfg["allowed_emails"] = [e.strip().lower() for e in emails if e.strip()]
    else:
        cfg.setdefault("allowed_emails", [])

    printed_gate = None
    printed_pass = None

    if gate_key:
        cfg["gate_key_hash"] = hash_vault_secret(gate_key)
        printed_gate = gate_key
    elif auto_generate or not cfg.get("gate_key_hash"):
        printed_gate = f"AGV-GATE-{secrets.token_urlsafe(14)}"
        cfg["gate_key_hash"] = hash_vault_secret(printed_gate)

    if passphrase:
        cfg["passphrase_hash"] = hash_vault_secret(passphrase)
        printed_pass = passphrase
    elif auto_generate or not cfg.get("passphrase_hash"):
        printed_pass = f"AgroAdmin!{secrets.token_urlsafe(10)}"
        cfg["passphrase_hash"] = hash_vault_secret(printed_pass)

    if rotate_totp or not cfg.get("totp_secret"):
        cfg["totp_secret"] = generate_totp_secret()
        cfg["last_totp_step"] = -1

    cfg["failed_attempts"] = 0
    cfg["locked_until_ts"] = 0
    cfg.setdefault("active_session_jtis", [])
    cfg.setdefault("used_stage_jtis", [])
    save_vault_config(cfg)

    uri = build_otpauth_uri(cfg["admin_id"], cfg["totp_secret"])
    current_code = compute_totp(cfg["totp_secret"], int(time.time() // 30))

    print("\n" + "=" * 68)
    print("  AGROVISION STEALTH ADMIN VAULT — LOCAL CONFIGURATION SAVED")
    print("=" * 68)
    print(f"Vault File         : {_ADMIN_VAULT_PATH}")
    print(f"Hidden Web URL     : /vault-ops-7f3a.html")
    print(f"Admin ID           : {cfg['admin_id']}")
    print(f"Admin WhatsApp     : +91 {cfg['admin_phone']}")
    print(f"Allowed Google(s)  : {', '.join(cfg['allowed_emails']) or '(None set — use --email you@gmail.com to enable)'}")
    if printed_gate:
        print(f"Secret Gate Key    : {printed_gate}")
    else:
        print("Secret Gate Key    : (Unchanged)")
    if printed_pass:
        print(f"Master Passphrase  : {printed_pass}")
    else:
        print("Master Passphrase  : (Unchanged)")
    print(f"TOTP Secret (Base32): {cfg['totp_secret']}")
    print(f"Authenticator URI  : {uri}")
    print(f"Current 6-digit TOTP: {current_code}")
    print("=" * 68 + "\n")


def main():
    parser = argparse.ArgumentParser(description="Configure AGROVISION Hidden Admin Vault")
    parser.add_argument("--init", action="store_true", help="Initialize with strong auto-generated credentials if missing")
    parser.add_argument("--status", action="store_true", help="Print masked Admin Vault status")
    parser.add_argument("--admin-id", type=str, help="Set Admin ID")
    parser.add_argument("--gate-key", type=str, help="Set custom Secret Gate Key (>= 8 chars)")
    parser.add_argument("--passphrase", type=str, help="Set custom Master Passphrase (>= 8 chars)")
    parser.add_argument("--phone", type=str, help="Set 10-digit Admin WhatsApp number")
    parser.add_argument("--email", action="append", help="Allowlisted Google email for Step-3 Google Auth (repeatable)")
    parser.add_argument("--rotate-totp", action="store_true", help="Generate a brand-new TOTP authenticator secret")
    args = parser.parse_args()

    if args.status:
        cfg = load_vault_config()
        if not cfg:
            print("Admin Vault is NOT initialized yet. Run: python admin_setup.py --init")
            return
        print("Admin Vault Status:")
        print(f"  admin_id      : {cfg['admin_id']}")
        print(f"  admin_phone   : +91 ******{str(cfg['admin_phone'])[-4:]}")
        print(f"  allowed_emails: {cfg['allowed_emails']}")
        print(f"  failed_attempts: {cfg.get('failed_attempts', 0)}")
        print(f"  active_sessions: {len(cfg.get('active_session_jtis') or [])}")
        return

    non_interactive = any([args.init, args.admin_id, args.gate_key, args.passphrase, args.phone, args.email, args.rotate_totp])
    if non_interactive:
        _init_or_update(
            admin_id=args.admin_id,
            gate_key=args.gate_key,
            passphrase=args.passphrase,
            phone=args.phone,
            emails=args.email,
            rotate_totp=args.rotate_totp,
            auto_generate=args.init,
        )
        return

    print("AGROVISION Interactive Admin Vault Setup (leave blank to auto-generate / keep existing)")
    aid = input("Admin ID [admin_adhayan]: ").strip() or None
    gk = getpass.getpass("Secret Gate Key (>=8 chars, blank = auto-generate): ").strip() or None
    pw = getpass.getpass("Master Passphrase (>=8 chars, blank = auto-generate): ").strip() or None
    ph = input(f"Admin WhatsApp Phone [{DEFAULT_RECIPIENT_PHONE}]: ").strip() or None
    em = input("Admin Google Email (optional, comma-separated): ").strip()
    emails = [x.strip() for x in em.split(",") if x.strip()] if em else None
    _init_or_update(
        admin_id=aid,
        gate_key=gk,
        passphrase=pw,
        phone=ph,
        emails=emails,
        rotate_totp=False,
        auto_generate=True,
    )


if __name__ == "__main__":
    main()
