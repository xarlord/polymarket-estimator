"""Tests for CLI module."""

import pytest
from typer.testing import CliRunner

from src.cli import app

runner = CliRunner()


def test_backtest_exception_handling(mocker):
    """Test that backtest command handles exceptions gracefully."""
    # Mock MarketDataFetcher so we get past the data fetching stage
    mock_fetcher = mocker.patch("src.cli.MarketDataFetcher")
    mock_df = mocker.MagicMock()
    mock_df.empty = False
    mock_fetcher.return_value.get_stock_data.return_value = mock_df

    # Mock BacktestEngine to raise an exception
    mock_engine = mocker.patch("src.cli.BacktestEngine")
    mock_engine.return_value.run.side_effect = Exception("Simulated engine error")

    # Run the command
    result = runner.invoke(app, ["backtest", "AAPL", "--strategy", "rsi"])

    # Verify exit code and error message
    assert result.exit_code == 1
    assert "Error backtesting: Simulated engine error" in result.stdout
