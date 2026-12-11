import os
import tempfile

os.environ["JWT_SECRET"] = "test-only-secret-that-is-long-enough-123456"
os.environ["PROVIDER_API_KEY"] = "test-provider-key"
os.environ["DATABASE_URL"] = f"sqlite:///{tempfile.gettempdir()}/turkcezeka-test.db"
os.environ["ALLOWED_MODELS"] = "gpt-4o-mini"
os.environ["DAILY_TOKEN_LIMIT"] = "100000"
os.environ["MONTHLY_TOKEN_LIMIT"] = "1000000"

from fastapi.testclient import TestClient

from app.main import app


def test_health_includes_request_id():
    with TestClient(app) as client:
        response = client.get("/health")
    assert response.status_code == 200
    assert response.headers["x-request-id"]
    assert response.json()["status"] == "ok"


def test_registration_usage_and_account_deletion_are_authenticated():
    with TestClient(app) as client:
        suffix = os.urandom(5).hex()
        registration = client.post(
            "/v1/auth/register",
            json={"email": f"{suffix}@example.com", "password": "secure-password-123"},
        )
        assert registration.status_code == 201, registration.text
        token = registration.json()["access_token"]
        headers = {"Authorization": f"Bearer {token}"}

        assert client.get("/v1/usage").status_code == 401
        usage = client.get("/v1/usage", headers=headers)
        assert usage.status_code == 200
        assert usage.json()["daily"]["input_tokens"] == 0
        deleted = client.delete("/v1/account", headers=headers)
        assert deleted.status_code == 200
        assert deleted.json() == {"deleted": True}
        assert client.get("/v1/usage", headers=headers).status_code == 401


def test_short_password_is_rejected():
    with TestClient(app) as client:
        response = client.post(
            "/v1/auth/register",
            json={"email": f"{os.urandom(5).hex()}@example.com", "password": "short123"},
        )
    assert response.status_code == 422
