from contextlib import asynccontextmanager
import numpy as np
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer

MODEL_NAME = "sentence-transformers/all-MiniLM-L6-v2"


class EmbedRequest(BaseModel):
    text: str


class EmbedResponse(BaseModel):
    embedding: list[float]


class BatchEmbedRequest(BaseModel):
    texts: list[str]


class BatchEmbedResponse(BaseModel):
    embeddings: list[list[float]]


@asynccontextmanager
async def lifespan(app: FastAPI):
    app.state.model = SentenceTransformer(MODEL_NAME)
    yield


app = FastAPI(title="Lost & Found Embedding Service", lifespan=lifespan)


@app.get("/health")
def health_check():
    return {"status": "ok", "model": MODEL_NAME}


@app.post("/embed", response_model=EmbedResponse)
def generate_embedding(req: EmbedRequest):
    cleaned_text = req.text.strip() if req.text else ""
    if not cleaned_text:
        raise HTTPException(status_code=400, detail="Text for embedding must not be empty.")

    model: SentenceTransformer = app.state.model
    vector = model.encode(cleaned_text, convert_to_numpy=True, normalize_embeddings=False)
    return EmbedResponse(embedding=np.asarray(vector, dtype=np.float64).tolist())


@app.post("/embed/batch", response_model=BatchEmbedResponse)
def generate_embeddings_batch(req: BatchEmbedRequest):
    if not req.texts:
        return BatchEmbedResponse(embeddings=[])

    cleaned_texts = [t.strip() if t else "" for t in req.texts]
    if any(not t for t in cleaned_texts):
        raise HTTPException(status_code=400, detail="Texts in batch must not be empty.")

    model: SentenceTransformer = app.state.model
    vectors = model.encode(
        cleaned_texts,
        batch_size=32,
        convert_to_numpy=True,
        normalize_embeddings=False,
    )
    double_matrix = np.asarray(vectors, dtype=np.float64)

    return BatchEmbedResponse(embeddings=double_matrix.tolist())
