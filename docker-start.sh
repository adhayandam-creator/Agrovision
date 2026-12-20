#!/usr/bin/env bash
set -e

mkdir -p /app/Data/agrovision/app/uploads /app/Data/agrovision/data /app/whatsapp_bridge/auth_info

# Start WhatsApp Bridge in background on port 8005
(
  cd /app/whatsapp_bridge
  exec node server.js
) &

# Start FastAPI AI Backend on Hugging Face Spaces default port (7860)
cd /app/Data/agrovision
exec uvicorn app.main:app --host 0.0.0.0 --port "${PORT:-7860}"
