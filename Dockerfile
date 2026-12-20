FROM python:3.11-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PORT=7860 \
    DATA_ROOT=/app/Data \
    WA_BRIDGE_URL=http://127.0.0.1:8005

# System deps for OpenCV + Node.js 20 for WhatsApp Bridge
RUN apt-get update && apt-get install -y --no-install-recommends \
    curl \
    ca-certificates \
    libgl1 \
    libglib2.0-0 \
    && curl -fsSL https://deb.nodesource.com/setup_20.x | bash - \
    && apt-get install -y --no-install-recommends nodejs \
    && rm -rf /var/lib/apt/lists/*

# Hugging Face Spaces non-root user (UID 1000)
RUN useradd -m -u 1000 user
WORKDIR /app

# Install Python dependencies first for layer caching
COPY Data/agrovision/requirements.txt /app/Data/agrovision/requirements.txt
RUN pip install --no-cache-dir --upgrade pip \
    && pip install --no-cache-dir -r /app/Data/agrovision/requirements.txt

# Install WhatsApp Bridge Node dependencies
COPY whatsapp_bridge/package.json whatsapp_bridge/package-lock.json /app/whatsapp_bridge/
RUN cd /app/whatsapp_bridge && npm ci --omit=dev

# Copy backend code, model weights, agronomic CSV/XLSX tables & WhatsApp bridge
COPY Data/agrovision /app/Data/agrovision
COPY Data/*.csv Data/*.xlsx Data/model_classes.json Data/pest_vision_model.keras Data/vision_v3_eval.json Data/dataset_v3_manifest.json /app/Data/
COPY whatsapp_bridge/server.js /app/whatsapp_bridge/server.js
COPY docker-start.sh /app/docker-start.sh

RUN sed -i 's/\r$//' /app/docker-start.sh \
    && chmod +x /app/docker-start.sh \
    && mkdir -p /app/Data/agrovision/app/uploads /app/Data/agrovision/data /app/whatsapp_bridge/auth_info \
    && chown -R user:user /app

USER user
EXPOSE 7860

CMD ["/app/docker-start.sh"]
