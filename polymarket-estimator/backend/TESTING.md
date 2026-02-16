# Test Documentation

## Running Tests

### Basic Test Run
```bash
cd backend
pytest tests/
```

### Run with Coverage
```bash
cd backend
pytest --cov=app --cov-report=html --cov-report=term
```

### Run Specific Test File
```bash
cd backend
pytest tests/api/test_markets.py
```

### Run Specific Test
```bash
cd backend
pytest tests/api/test_markets.py::test_get_markets
```

### Run with Verbose Output
```bash
cd backend
pytest -v tests/
```

## Test Structure

```
tests/
├── conftest.py              # Test fixtures and configuration
├── api/                     # API endpoint tests
│   ├── test_markets.py      # Market API endpoint tests
│   └── test_websocket.py    # WebSocket connection tests
├── core/                    # Core functionality tests
│   ├── test_config.py       # Configuration tests
│   ├── test_database.py     # Database connection tests
│   └── test_redis.py        # Redis client tests
├── integration/             # Integration tests
├── models/                  # Model tests
├── services/                # Service layer tests
└── workers/                 # Background worker tests
```

## Test Fixtures

### Database Fixture
```python
async def db_session(engine) -> AsyncGenerator[AsyncSession, None]:
    """In-memory SQLite database for testing."""
```

### Redis Mock
```python
def mock_redis():
    """Mock Redis client for testing."""
```

## Coverage Goals

- **Target**: 80% minimum coverage
- **Current Status**: Tests recovered, coverage pending verification

## CI/CD Integration

Tests should run in CI/CD pipeline with:
1. pytest with coverage reporting
2. Coverage threshold enforcement
3. HTML coverage report generation
4. Fail build if coverage below threshold

## Notes

- Tests use in-memory SQLite for speed
- Redis is mocked to avoid external dependencies
- Async tests use pytest-asyncio
- Database is reset between tests
