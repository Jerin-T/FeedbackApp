import pytest
import os
from unittest.mock import MagicMock

@pytest.fixture
def mock_llm():
    """Fixture to mock the Llama model to avoid loading 800MB+ in tests."""
    mock = MagicMock()
    # default mock response structure
    mock.return_value = {
        'choices': [{
            'text': "\nSEVERITY: LOW\nSUGGESTION: Test suggestion\nFIXED CODE:\nprint('hello')"
        }]
    }
    return mock

@pytest.fixture(autouse=True)
def mock_env_vars(monkeypatch):
    """Ensure consistent environment variables for testing."""
    monkeypatch.setenv("INTERNAL_KEY", "test-secret-key")
