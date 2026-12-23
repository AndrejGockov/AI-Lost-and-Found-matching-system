FROM python:3.11-slim

WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends \
    libgl1 \
    && rm -rf /var/lib/apt/lists/*

RUN pip install --no-cache-dir torch --index-url https://download.pytorch.org/whl/cpu \
    && pip install --no-cache-dir \
        fastapi \
        "uvicorn[standard]" \
        numpy \
        pillow \
        pydantic \
        sentence-transformers

COPY embed_service.py .

EXPOSE 8000

CMD ["uvicorn", "embed_service:app", "--host", "0.0.0.0", "--port", "8000"]