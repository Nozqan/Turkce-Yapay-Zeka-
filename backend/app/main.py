import hashlib
import hmac
import json
import logging
import os
import re
import secrets
import time
import uuid
from contextlib import asynccontextmanager
from datetime import datetime, timedelta, timezone
from typing import Annotated, Any

import httpx
import jwt
from dotenv import load_dotenv
from fastapi import Depends, FastAPI, Header, HTTPException, Request, Response
from fastapi.middleware.cors import CORSMiddleware
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, ConfigDict, EmailStr, Field, field_validator
from slowapi import Limiter, _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from slowapi.util import get_remote_address
from sqlalchemy import BigInteger, DateTime, ForeignKey, Integer, String, UniqueConstraint, create_engine, func, select
from sqlalchemy.orm import DeclarativeBase, Mapped, Session, mapped_column, sessionmaker


load_dotenv()
logger = logging.getLogger("turkcezeka")

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./turkcezeka.db")
JWT_SECRET = os.getenv("JWT_SECRET", "")
JWT_ISSUER = os.getenv("JWT_ISSUER", "turkce-zeka-backend")
JWT_EXPIRE_MINUTES = int(os.getenv("JWT_EXPIRE_MINUTES", "30"))
PROVIDER_API_KEY = os.getenv("PROVIDER_API_KEY", "")
PROVIDER_BASE_URL = os.getenv("PROVIDER_BASE_URL", "https://api.openai.com").rstrip("/")
ALLOWED_MODELS = {item.strip() for item in os.getenv("ALLOWED_MODELS", "gpt-4o-mini").split(",") if item.strip()}
DAILY_TOKEN_LIMIT = max(0, int(os.getenv("DAILY_TOKEN_LIMIT", "100000")))
MONTHLY_TOKEN_LIMIT = max(0, int(os.getenv("MONTHLY_TOKEN_LIMIT", "1000000")))
try:
    MODEL_PRICES: dict[str, dict[str, float]] = json.loads(os.getenv("MODEL_PRICES_JSON", "{}"))
except json.JSONDecodeError:
    MODEL_PRICES = {}

if not DATABASE_URL.startswith(("postgresql+", "sqlite:")):
    raise RuntimeError("DATABASE_URL must use PostgreSQL or SQLite.")
if DATABASE_URL.startswith("sqlite:") and DATABASE_URL != "sqlite:///./turkcezeka.db":
    SQLITE_ARGS = {"check_same_thread": False}
else:
    SQLITE_ARGS = {"check_same_thread": False} if DATABASE_URL.startswith("sqlite:") else {}
engine = create_engine(DATABASE_URL, pool_pre_ping=True, connect_args=SQLITE_ARGS)
SessionLocal = sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)


class Base(DeclarativeBase):
    pass


class User(Base):
    __tablename__ = "users"
    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    email: Mapped[str] = mapped_column(String(254), unique=True, index=True)
    password_hash: Mapped[str] = mapped_column(String(256))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))


class UsageRecord(Base):
    __tablename__ = "usage_records"
    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    model: Mapped[str] = mapped_column(String(120), index=True)
    input_tokens: Mapped[int] = mapped_column(Integer)
    output_tokens: Mapped[int] = mapped_column(Integer)
    estimated: Mapped[bool] = mapped_column(default=False)
    cost_micros: Mapped[int | None] = mapped_column(BigInteger, nullable=True)
    request_id: Mapped[str] = mapped_column(String(36), unique=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True)


class IdempotencyRecord(Base):
    __tablename__ = "idempotency_records"
    __table_args__ = (UniqueConstraint("user_id", "key", name="uq_idempotency_user_key"),)
    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    key: Mapped[str] = mapped_column(String(128))
    response_json: Mapped[str] = mapped_column(String(100000))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))


class Credentials(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)
    email: EmailStr
    password: str = Field(min_length=12, max_length=128)

    @field_validator("password")
    @classmethod
    def reject_weak_password(cls, value: str) -> str:
        if not any(char.isalpha() for char in value) or not any(char.isdigit() for char in value):
            raise ValueError("Password must contain letters and numbers.")
        return value


class ChatMessageInput(BaseModel):
    role: str = Field(pattern="^(system|user|assistant)$")
    content: str = Field(min_length=1, max_length=40_000)


class ChatInput(BaseModel):
    model: str = Field(min_length=1, max_length=120)
    messages: list[ChatMessageInput] = Field(min_length=1, max_length=100)
    max_tokens: int = Field(default=1024, ge=1, le=16_384)
    temperature: float = Field(default=0.7, ge=0, le=2)
    top_p: float = Field(default=1.0, gt=0, le=1)

    @field_validator("messages")
    @classmethod
    def cap_message_size(cls, value: list[ChatMessageInput]) -> list[ChatMessageInput]:
        if sum(len(item.content) for item in value) > 200_000:
            raise ValueError("Combined message text exceeds the request limit.")
        return value


class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    expires_in: int


bearer = HTTPBearer(auto_error=False)
limiter = Limiter(key_func=get_remote_address, default_limits=["120/minute"])


def get_db():
    session = SessionLocal()
    try:
        yield session
    finally:
        session.close()


def hash_password(password: str, salt: bytes | None = None) -> str:
    salt = salt or secrets.token_bytes(16)
    digest = hashlib.scrypt(password.encode(), salt=salt, n=2**14, r=8, p=1, dklen=32)
    return f"scrypt${salt.hex()}${digest.hex()}"


def verify_password(password: str, encoded: str) -> bool:
    try:
        algorithm, salt_hex, digest_hex = encoded.split("$")
        if algorithm != "scrypt":
            return False
        expected = bytes.fromhex(digest_hex)
        actual = hashlib.scrypt(password.encode(), salt=bytes.fromhex(salt_hex), n=2**14, r=8, p=1, dklen=32)
        return hmac.compare_digest(actual, expected)
    except (ValueError, TypeError):
        return False


def token_for(user: User) -> TokenResponse:
    expires = timedelta(minutes=JWT_EXPIRE_MINUTES)
    now = datetime.now(timezone.utc)
    token = jwt.encode(
        {"sub": user.id, "iss": JWT_ISSUER, "iat": now, "exp": now + expires, "jti": str(uuid.uuid4())},
        JWT_SECRET,
        algorithm="HS256",
    )
    return TokenResponse(access_token=token, expires_in=int(expires.total_seconds()))


def current_user(
    credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(bearer)],
    db: Annotated[Session, Depends(get_db)],
) -> User:
    if credentials is None or not JWT_SECRET:
        raise HTTPException(status_code=401, detail="Authentication required.")
    try:
        payload = jwt.decode(credentials.credentials, JWT_SECRET, algorithms=["HS256"], issuer=JWT_ISSUER)
        user_id = payload.get("sub")
    except jwt.PyJWTError:
        raise HTTPException(status_code=401, detail="Invalid or expired session.") from None
    user = db.get(User, user_id) if isinstance(user_id, str) else None
    if user is None:
        raise HTTPException(status_code=401, detail="Invalid or expired session.")
    return user


def approximate_tokens(text: str) -> int:
    return max(1, (len(text) + 3) // 4)


def utc_boundaries() -> tuple[datetime, datetime]:
    now = datetime.now(timezone.utc)
    day = now.replace(hour=0, minute=0, second=0, microsecond=0)
    month = day.replace(day=1)
    return day, month


def usage_totals(db: Session, user_id: str, start: datetime) -> tuple[int, int]:
    row = db.execute(
        select(func.coalesce(func.sum(UsageRecord.input_tokens), 0),
               func.coalesce(func.sum(UsageRecord.output_tokens), 0))
        .where(UsageRecord.user_id == user_id, UsageRecord.created_at >= start)
    ).one()
    return int(row[0]), int(row[1])


@asynccontextmanager
async def lifespan(_: FastAPI):
    if not JWT_SECRET or len(JWT_SECRET.encode()) < 32:
        raise RuntimeError("JWT_SECRET must be set to at least 32 bytes.")
    if PROVIDER_BASE_URL.startswith("http://") or not PROVIDER_BASE_URL.startswith("https://"):
        raise RuntimeError("PROVIDER_BASE_URL must use HTTPS.")
    Base.metadata.create_all(bind=engine)
    yield


app = FastAPI(title="Türkçe Zekâ Kullanım Servisi", version="1.0.0", lifespan=lifespan)
app.state.limiter = limiter
app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)
cors_origins = [origin.strip() for origin in os.getenv("ALLOWED_CORS_ORIGINS", "").split(",") if origin.strip()]
app.add_middleware(
    CORSMiddleware,
    allow_origins=cors_origins,
    allow_credentials=False,
    allow_methods=["GET", "POST", "DELETE"],
    allow_headers=["Authorization", "Content-Type", "Idempotency-Key"],
    expose_headers=["X-Request-ID"],
)


@app.middleware("http")
async def request_context(request: Request, call_next):
    request_id = str(uuid.uuid4())
    request.state.request_id = request_id
    try:
        response = await call_next(request)
    except Exception:
        logger.exception("Unhandled request error request_id=%s", request_id)
        response = Response(
            content=json.dumps({"detail": "Internal service error.", "request_id": request_id}),
            status_code=500,
            media_type="application/json",
        )
    response.headers["X-Request-ID"] = request_id
    response.headers["Cache-Control"] = "no-store"
    return response


@app.get("/health")
@limiter.limit("30/minute")
def health(request: Request):
    return {"status": "ok", "service": "turkce-zeka", "timestamp": datetime.now(timezone.utc).isoformat()}


@app.post("/v1/auth/register", response_model=TokenResponse, status_code=201)
@limiter.limit("5/hour")
def register(payload: Credentials, request: Request, db: Annotated[Session, Depends(get_db)]):
    email = str(payload.email).lower()
    if db.scalar(select(User.id).where(User.email == email)):
        raise HTTPException(status_code=409, detail="An account with this email already exists.")
    user = User(email=email, password_hash=hash_password(payload.password))
    db.add(user)
    db.commit()
    db.refresh(user)
    return token_for(user)


@app.post("/v1/auth/login", response_model=TokenResponse)
@limiter.limit("10/minute")
def login(payload: Credentials, request: Request, db: Annotated[Session, Depends(get_db)]):
    user = db.scalar(select(User).where(User.email == str(payload.email).lower()))
    if user is None or not verify_password(payload.password, user.password_hash):
        raise HTTPException(status_code=401, detail="Email or password is incorrect.")
    return token_for(user)


@app.get("/v1/usage")
@limiter.limit("60/minute")
def get_usage(
    request: Request,
    db: Annotated[Session, Depends(get_db)],
    user: Annotated[User, Depends(current_user)],
):
    day, month = utc_boundaries()
    daily = usage_totals(db, user.id, day)
    monthly = usage_totals(db, user.id, month)
    rows = db.execute(
        select(UsageRecord.model, func.sum(UsageRecord.input_tokens), func.sum(UsageRecord.output_tokens))
        .where(UsageRecord.user_id == user.id)
        .group_by(UsageRecord.model)
    ).all()
    return {
        "daily": {"input_tokens": daily[0], "output_tokens": daily[1], "limit": DAILY_TOKEN_LIMIT},
        "monthly": {"input_tokens": monthly[0], "output_tokens": monthly[1], "limit": MONTHLY_TOKEN_LIMIT},
        "models": [
            {"model": model, "input_tokens": int(inputs), "output_tokens": int(outputs)}
            for model, inputs, outputs in rows
        ],
        "cost": "unknown unless configured per model",
    }


@app.post("/v1/chat/completions")
@limiter.limit("30/minute")
async def create_completion(
    payload: ChatInput,
    request: Request,
    db: Annotated[Session, Depends(get_db)],
    user: Annotated[User, Depends(current_user)],
    idempotency_key: Annotated[str | None, Header(alias="Idempotency-Key")] = None,
):
    request_id = request.state.request_id
    if payload.model not in ALLOWED_MODELS:
        raise HTTPException(status_code=400, detail="This model is not enabled for this service.")
    if not PROVIDER_API_KEY:
        raise HTTPException(status_code=503, detail="Provider is not configured.")
    if idempotency_key:
        if not re.fullmatch(r"[A-Za-z0-9._:-]{8,128}", idempotency_key):
            raise HTTPException(status_code=400, detail="Invalid idempotency key.")
        previous = db.scalar(
            select(IdempotencyRecord).where(
                IdempotencyRecord.user_id == user.id, IdempotencyRecord.key == idempotency_key
            )
        )
        if previous:
            return json.loads(previous.response_json)

    day, month = utc_boundaries()
    daily = usage_totals(db, user.id, day)
    monthly = usage_totals(db, user.id, month)
    text = "\n".join(message.content for message in payload.messages)
    prompt_estimate = approximate_tokens(text)
    requested = prompt_estimate + payload.max_tokens
    if DAILY_TOKEN_LIMIT and sum(daily) + requested > DAILY_TOKEN_LIMIT:
        raise HTTPException(status_code=429, detail="Daily token limit reached.")
    if MONTHLY_TOKEN_LIMIT and sum(monthly) + requested > MONTHLY_TOKEN_LIMIT:
        raise HTTPException(status_code=429, detail="Monthly token limit reached.")

    upstream = {
        "model": payload.model,
        "messages": [item.model_dump() for item in payload.messages],
        "max_tokens": payload.max_tokens,
        "temperature": payload.temperature,
        "top_p": payload.top_p,
        "stream": False,
    }
    try:
        async with httpx.AsyncClient(timeout=httpx.Timeout(50, connect=10), follow_redirects=False) as client:
            provider_response = await client.post(
                f"{PROVIDER_BASE_URL}/v1/chat/completions",
                json=upstream,
                headers={"Authorization": f"Bearer {PROVIDER_API_KEY}", "Content-Type": "application/json"},
            )
    except httpx.TimeoutException:
        raise HTTPException(status_code=504, detail="Provider request timed out.") from None
    except httpx.RequestError:
        raise HTTPException(status_code=502, detail="Provider is temporarily unavailable.") from None

    if provider_response.status_code in (401, 403):
        raise HTTPException(status_code=502, detail="Provider credentials are invalid.")
    if provider_response.status_code == 429:
        raise HTTPException(status_code=429, detail="Provider rate limit reached.")
    if provider_response.status_code >= 500:
        raise HTTPException(status_code=502, detail="Provider returned a temporary error.")
    if provider_response.status_code >= 400:
        raise HTTPException(status_code=400, detail="Provider rejected the request.")
    try:
        result = provider_response.json()
        answer = result["choices"][0]["message"]["content"]
        if not isinstance(answer, str) or not answer.strip():
            raise ValueError("empty response")
    except (ValueError, KeyError, TypeError, IndexError):
        raise HTTPException(status_code=502, detail="Provider returned an invalid response.") from None

    provider_usage = result.get("usage") or {}
    input_tokens = provider_usage.get("prompt_tokens")
    output_tokens = provider_usage.get("completion_tokens")
    estimated = not isinstance(input_tokens, int) or not isinstance(output_tokens, int)
    input_tokens = input_tokens if isinstance(input_tokens, int) else prompt_estimate
    output_tokens = output_tokens if isinstance(output_tokens, int) else approximate_tokens(answer)
    prices = MODEL_PRICES.get(payload.model)
    cost_micros = None
    if isinstance(prices, dict) and isinstance(prices.get("input_per_million"), (int, float)) and isinstance(
        prices.get("output_per_million"), (int, float)
    ):
        cost_micros = round(
            input_tokens * prices["input_per_million"] + output_tokens * prices["output_per_million"]
        )

    record = UsageRecord(
        user_id=user.id,
        model=payload.model,
        input_tokens=input_tokens,
        output_tokens=output_tokens,
        estimated=estimated,
        cost_micros=cost_micros,
        request_id=request_id,
    )
    db.add(record)
    response_body: dict[str, Any] = {
        "id": request_id,
        "object": "chat.completion",
        "created": int(time.time()),
        "model": payload.model,
        "choices": [{"index": 0, "message": {"role": "assistant", "content": answer}, "finish_reason": "stop"}],
        "usage": {
            "prompt_tokens": input_tokens,
            "completion_tokens": output_tokens,
            "total_tokens": input_tokens + output_tokens,
            "estimated": estimated,
        },
        "cost_micros": cost_micros,
    }
    if idempotency_key:
        db.add(IdempotencyRecord(user_id=user.id, key=idempotency_key, response_json=json.dumps(response_body)))
    db.commit()
    return response_body


@app.delete("/v1/account")
@limiter.limit("5/hour")
def delete_account(
    request: Request,
    db: Annotated[Session, Depends(get_db)],
    user: Annotated[User, Depends(current_user)],
):
    db.query(UsageRecord).filter(UsageRecord.user_id == user.id).delete(synchronize_session=False)
    db.query(IdempotencyRecord).filter(IdempotencyRecord.user_id == user.id).delete(synchronize_session=False)
    db.delete(user)
    db.commit()
    return {"deleted": True}
