import base64
from contextlib import asynccontextmanager
import io
import numpy as np
from fastapi import FastAPI, HTTPException
from PIL import Image
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer

TEXT_MODEL_NAME = "sentence-transformers/all-MiniLM-L6-v2"
IMAGE_MODEL_NAME = "sentence-transformers/clip-ViT-B-32"


class EmbedRequest(BaseModel):
    text: str


class EmbedResponse(BaseModel):
    embedding: list[float]


class BatchEmbedRequest(BaseModel):
    texts: list[str]


class BatchEmbedResponse(BaseModel):
    embeddings: list[list[float]]


class ImageEmbedRequest(BaseModel):
    image_base64: str


class BatchImageEmbedRequest(BaseModel):
    images_base64: list[str]


def _decode_image(b64: str) -> Image.Image:
    cleaned = b64.strip() if b64 else ""
    if not cleaned:
        raise HTTPException(status_code=400, detail="Image payload must not be empty.")
    try:
        raw = base64.b64decode(cleaned, validate=True)
        return Image.open(io.BytesIO(raw)).convert("RGB")
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Invalid image payload: {exc}") from exc


@asynccontextmanager
async def lifespan(app: FastAPI):
    app.state.text_model = SentenceTransformer(TEXT_MODEL_NAME)
    app.state.image_model = SentenceTransformer(IMAGE_MODEL_NAME)
    yield


app = FastAPI(title="Lost & Found Embedding Service", lifespan=lifespan)


@app.get("/health")
def health_check():
    return {
        "status": "ok",
        "text_model": TEXT_MODEL_NAME,
        "image_model": IMAGE_MODEL_NAME,
    }


@app.post("/embed", response_model=EmbedResponse)
def generate_embedding(req: EmbedRequest):
    cleaned_text = req.text.strip() if req.text else ""
    if not cleaned_text:
        raise HTTPException(status_code=400, detail="Text for embedding must not be empty.")

    model: SentenceTransformer = app.state.text_model
    vector = model.encode(cleaned_text, convert_to_numpy=True, normalize_embeddings=False)
    return EmbedResponse(embedding=np.asarray(vector, dtype=np.float64).tolist())


@app.post("/embed/batch", response_model=BatchEmbedResponse)
def generate_embeddings_batch(req: BatchEmbedRequest):
    if not req.texts:
        return BatchEmbedResponse(embeddings=[])

    cleaned_texts = [t.strip() if t else "" for t in req.texts]
    if any(not t for t in cleaned_texts):
        raise HTTPException(status_code=400, detail="Texts in batch must not be empty.")

    model: SentenceTransformer = app.state.text_model
    vectors = model.encode(
        cleaned_texts,
        batch_size=32,
        convert_to_numpy=True,
        normalize_embeddings=False,
    )
    return BatchEmbedResponse(embeddings=np.asarray(vectors, dtype=np.float64).tolist())


@app.post("/embed/image", response_model=EmbedResponse)
def generate_image_embedding(req: ImageEmbedRequest):
    img = _decode_image(req.image_base64)
    model: SentenceTransformer = app.state.image_model
    vector = model.encode(img, convert_to_numpy=True, normalize_embeddings=False)
    return EmbedResponse(embedding=np.asarray(vector, dtype=np.float64).tolist())


@app.post("/embed/image/batch", response_model=BatchEmbedResponse)
def generate_image_embeddings_batch(req: BatchImageEmbedRequest):
    if not req.images_base64:
        return BatchEmbedResponse(embeddings=[])

    images = [_decode_image(b64) for b64 in req.images_base64]
    model: SentenceTransformer = app.state.image_model
    vectors = model.encode(
        images,
        batch_size=16,
        convert_to_numpy=True,
        normalize_embeddings=False,
    )
    return BatchEmbedResponse(embeddings=np.asarray(vectors, dtype=np.float64).tolist())
