"""Additional tests for Polymarket client to achieve 100% coverage."""

import pytest
from app.services.polymarket import PolymarketClient


def test_calculate_spread_with_none_values():
    """Test calculate_spread returns None when values are None."""
    result = PolymarketClient.calculate_spread(None, None)
    assert result is None

    result = PolymarketClient.calculate_spread(1.0, None)
    assert result is None

    result = PolymarketClient.calculate_spread(None, 1.0)
    assert result is None


def test_calculate_spread_with_valid_values():
    """Test calculate_spread returns correct spread."""
    result = PolymarketClient.calculate_spread(1.5, 1.0)
    assert result == 0.5
