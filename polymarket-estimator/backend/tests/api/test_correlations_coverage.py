"""Unit tests for correlation API routes to achieve full coverage."""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch
from datetime import datetime, timezone

from app.api.routes.correlations import (
    get_market_correlations,
    get_divergent_pairs,
    get_correlation_history,
)
from app.models import Market, Correlation


@pytest.mark.asyncio
async def test_get_market_correlations_full_coverage():
    """Test full coverage of get_market_correlations endpoint."""

    # Create mock session
    mock_session = AsyncMock()
    mock_result = MagicMock()
    mock_scalars = MagicMock()

    # Mock market exists
    mock_market = Market(
        id=1,
        polymarket_id="0x123",
        question="Test Market?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    mock_result.scalar_one_or_none.return_value = mock_market

    # Mock correlations query
    mock_correlations_result = MagicMock()
    mock_correlation = Correlation(
        id=1,
        market_id_1=1,
        market_id_2=2,
        pearson_correlation=0.85,
        spearman_correlation=0.82,
        p_value=0.021,
        sample_size=24,
        calculated_at=datetime.now(timezone.utc),
    )
    mock_correlations_scalars = MagicMock()
    mock_correlations_scalars.all.return_value = [mock_correlation]
    mock_correlations_result.scalars.return_value = mock_correlations_scalars

    # Mock other market query
    mock_other_market_result = MagicMock()
    mock_other_market = Market(
        id=2,
        polymarket_id="0x456",
        question="Other Market?",
        outcome_type="BINARY",
        token_price=0.60,
    )
    mock_other_market_result.scalar_one_or_none.return_value = mock_other_market

    # Setup execute to return different results based on query
    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_result  # Market query
        elif execute_call_count[0] == 2:
            return mock_correlations_result  # Correlations query
        else:
            return mock_other_market_result  # Other market query

    mock_session.execute = mock_execute

    # Call the function
    result = await get_market_correlations(
        market_id=1,
        min_correlation=0.5,
        limit=10,
        db=mock_session,
    )

    # Verify result structure
    assert result["market_id"] == 1
    assert result["market_question"] == "Test Market?"
    assert len(result["correlations"]) == 1
    assert result["correlations"][0]["market_id"] == 2
    assert result["correlations"][0]["correlation_coefficient"] == 0.85
    assert result["correlations"][0]["p_value"] == 0.021
    assert result["correlations"][0]["current_price_a"] == 0.50
    assert result["correlations"][0]["current_price_b"] == 0.60


@pytest.mark.asyncio
async def test_get_divergent_pairs_full_coverage():
    """Test full coverage of get_divergent_pairs endpoint."""

    # Create mock session
    mock_session = AsyncMock()

    # Mock correlations query - return high correlations
    mock_corr_result = MagicMock()
    mock_correlation = Correlation(
        id=1,
        market_id_1=1,
        market_id_2=2,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
        calculated_at=datetime.now(timezone.utc),
    )
    mock_corr_scalars = MagicMock()
    mock_corr_scalars.all.return_value = [mock_correlation]
    mock_corr_result.scalars.return_value = mock_corr_scalars

    # Mock market queries
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.70,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.40,  # Large divergence
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    # Setup execute to return different results
    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_corr_result
        elif execute_call_count[0] == 2:
            return mock_m1_result
        else:
            return mock_m2_result

    mock_session.execute = mock_execute

    # Call the function
    result = await get_divergent_pairs(
        min_correlation=0.7,
        min_divergence=5.0,
        limit=20,
        db=mock_session,
    )

    # Verify result structure
    assert "divergent_pairs" in result
    assert len(result["divergent_pairs"]) == 1
    pair = result["divergent_pairs"][0]
    assert pair["market_a"]["id"] == 1
    assert pair["market_b"]["id"] == 2
    assert pair["correlation_coefficient"] == 0.85
    assert "divergence_pct" in pair


@pytest.mark.asyncio
async def test_get_divergent_pairs_below_threshold():
    """Test divergent pairs when divergence is below threshold."""

    # Create mock session
    mock_session = AsyncMock()

    # Mock correlations query
    mock_corr_result = MagicMock()
    mock_correlation = Correlation(
        id=1,
        market_id_1=1,
        market_id_2=2,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    mock_corr_scalars = MagicMock()
    mock_corr_scalars.all.return_value = [mock_correlation]
    mock_corr_result.scalars.return_value = mock_corr_scalars

    # Mock markets with similar prices (low divergence)
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.51,  # Very similar
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_corr_result
        elif execute_call_count[0] == 2:
            return mock_m1_result
        else:
            return mock_m2_result

    mock_session.execute = mock_execute

    # Call with high divergence threshold
    result = await get_divergent_pairs(
        min_correlation=0.7,
        min_divergence=20.0,  # Very high threshold
        limit=20,
        db=mock_session,
    )

    # Should return empty list
    assert result["divergent_pairs"] == []


@pytest.mark.asyncio
async def test_get_divergent_pairs_limit_reached():
    """Test divergent pairs stops when limit is reached."""

    # Create mock session
    mock_session = AsyncMock()

    # Create multiple correlations
    correlations = []
    for i in range(5):
        corr = Correlation(
            id=i,
            market_id_1=2*i + 1,
            market_id_2=2*i + 2,
            pearson_correlation=0.85,
            p_value=0.021,
            sample_size=24,
        )
        correlations.append(corr)

    mock_corr_result = MagicMock()
    mock_corr_scalars = MagicMock()
    mock_corr_scalars.all.return_value = correlations
    mock_corr_result.scalars.return_value = mock_corr_scalars

    # Create mock markets for first pair only (then break due to limit)
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.70,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.40,
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_corr_result
        elif execute_call_count[0] == 2:
            return mock_m1_result
        else:
            return mock_m2_result

    mock_session.execute = mock_execute

    # Call with limit=1
    result = await get_divergent_pairs(
        min_correlation=0.7,
        min_divergence=5.0,
        limit=1,  # Only get 1 result
        db=mock_session,
    )

    # Should return only 1 pair
    assert len(result["divergent_pairs"]) == 1


@pytest.mark.asyncio
async def test_get_correlation_history_full_coverage():
    """Test full coverage of get_correlation_history endpoint."""

    # Create mock session
    mock_session = AsyncMock()

    # Mock markets
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.60,
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    # Mock correlation
    mock_correlation = Correlation(
        id=1,
        market_id_1=1,
        market_id_2=2,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
        calculated_at=datetime.now(timezone.utc),
    )

    mock_corr_result = MagicMock()
    mock_corr_result.scalar_one_or_none.return_value = mock_correlation

    # Setup execute to return different results
    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_m1_result  # First market query
        elif execute_call_count[0] == 2:
            return mock_m2_result  # Second market query
        else:
            return mock_corr_result  # Correlation query

    mock_session.execute = mock_execute

    # Call the function
    result = await get_correlation_history(
        market_id=1,
        correlated_id=2,
        hours=24,
        db=mock_session,
    )

    # Verify result structure
    assert result["market_a_id"] == 1
    assert result["market_b_id"] == 2
    assert "current_correlation" in result
    assert result["current_correlation"]["correlation_coefficient"] == 0.85
    assert result["current_correlation"]["p_value"] == 0.021
    assert "history" in result
    assert result["history"] == []


@pytest.mark.asyncio
async def test_get_correlation_history_correlation_not_found():
    """Test correlation history when correlation doesn't exist."""

    # Create mock session
    mock_session = AsyncMock()

    # Mock markets exist
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.50,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.60,
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    # Mock correlation not found
    mock_corr_result = MagicMock()
    mock_corr_result.scalar_one_or_none.return_value = None

    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_m1_result
        elif execute_call_count[0] == 2:
            return mock_m2_result
        else:
            return mock_corr_result

    mock_session.execute = mock_execute

    # Should raise 404
    from fastapi import HTTPException
    with pytest.raises(HTTPException) as exc_info:
        await get_correlation_history(
            market_id=1,
            correlated_id=2,
            hours=24,
            db=mock_session,
        )

    assert exc_info.value.status_code == 404


@pytest.mark.asyncio
async def test_get_market_correlations_market_not_found():
    """Test get_market_correlations when market doesn't exist."""

    mock_session = AsyncMock()
    mock_result = MagicMock()
    mock_result.scalar_one_or_none.return_value = None  # Market not found

    async def mock_execute(query):
        return mock_result

    mock_session.execute = mock_execute

    # Should raise 404
    from fastapi import HTTPException
    with pytest.raises(HTTPException) as exc_info:
        await get_market_correlations(
            market_id=999,
            min_correlation=0.5,
            limit=10,
            db=mock_session,
        )

    assert exc_info.value.status_code == 404


@pytest.mark.asyncio
async def test_get_divergent_pairs_skips_missing_markets_in_loop():
    """Test that divergent pairs loop skips pairs where one market is missing."""

    mock_session = AsyncMock()

    # Create two correlations - one with both markets, one with one missing
    mock_correlation1 = Correlation(
        id=1,
        market_id_1=1,
        market_id_2=2,
        pearson_correlation=0.85,
        p_value=0.021,
        sample_size=24,
    )
    mock_correlation2 = Correlation(
        id=2,
        market_id_1=3,
        market_id_2=4,
        pearson_correlation=0.90,
        p_value=0.01,
        sample_size=24,
    )

    mock_corr_result = MagicMock()
    mock_corr_scalars = MagicMock()
    mock_corr_scalars.all.return_value = [mock_correlation1, mock_correlation2]
    mock_corr_result.scalars.return_value = mock_corr_scalars

    # First pair: both markets exist with high divergence
    mock_market1 = Market(
        id=1,
        polymarket_id="0x123",
        question="Market 1?",
        outcome_type="BINARY",
        token_price=0.70,
    )
    mock_market2 = Market(
        id=2,
        polymarket_id="0x456",
        question="Market 2?",
        outcome_type="BINARY",
        token_price=0.40,
    )

    # Second pair: only one market exists (the other returns None)
    mock_market3 = Market(
        id=3,
        polymarket_id="0x789",
        question="Market 3?",
        outcome_type="BINARY",
        token_price=0.55,
    )

    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = mock_market1

    mock_m2_result = MagicMock()
    mock_m2_result.scalar_one_or_none.return_value = mock_market2

    mock_m3_result = MagicMock()
    mock_m3_result.scalar_one_or_none.return_value = mock_market3

    mock_m4_result = MagicMock()
    mock_m4_result.scalar_one_or_none.return_value = None  # Market 4 doesn't exist

    execute_call_count = [0]
    async def mock_execute(query):
        execute_call_count[0] += 1
        if execute_call_count[0] == 1:
            return mock_corr_result
        elif execute_call_count[0] == 2:
            return mock_m1_result
        elif execute_call_count[0] == 3:
            return mock_m2_result
        elif execute_call_count[0] == 4:
            return mock_m3_result
        else:
            return mock_m4_result

    mock_session.execute = mock_execute

    # Call the function
    result = await get_divergent_pairs(
        min_correlation=0.7,
        min_divergence=5.0,
        limit=20,
        db=mock_session,
    )

    # Should only return the first pair (second pair is skipped due to missing market)
    assert len(result["divergent_pairs"]) == 1
    assert result["divergent_pairs"][0]["market_a"]["id"] == 1


@pytest.mark.asyncio
async def test_get_correlation_history_first_market_not_found():
    """Test correlation history when first market doesn't exist."""

    mock_session = AsyncMock()

    # First market doesn't exist
    mock_m1_result = MagicMock()
    mock_m1_result.scalar_one_or_none.return_value = None

    async def mock_execute(query):
        return mock_m1_result

    mock_session.execute = mock_execute

    # Should raise 404
    from fastapi import HTTPException
    with pytest.raises(HTTPException) as exc_info:
        await get_correlation_history(
            market_id=999,
            correlated_id=2,
            hours=24,
            db=mock_session,
        )

    assert exc_info.value.status_code == 404
    assert "not found" in exc_info.value.detail.lower()
