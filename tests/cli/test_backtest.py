import pytest
from unittest.mock import patch, MagicMock
from typer.testing import CliRunner
from src.cli import app
import pandas as pd

runner = CliRunner()

def test_backtest_exception_handling():
    """Test that the backtest command properly handles and exits on exceptions."""
    # Mock MarketDataFetcher so we don't actually fetch data
    with patch("src.cli.MarketDataFetcher") as mock_fetcher:
        # Set up mock instance
        mock_fetcher_instance = MagicMock()
        # Ensure df is not empty to pass the first check
        mock_df = pd.DataFrame({"Close": [1.0, 2.0]})
        mock_fetcher_instance.get_stock_data.return_value = mock_df
        mock_fetcher.return_value = mock_fetcher_instance

        # Mock BacktestEngine to raise an exception
        with patch("src.cli.BacktestEngine") as mock_engine_class:
            mock_engine_instance = MagicMock()
            mock_engine_instance.run.side_effect = Exception("Simulated backtest error")
            mock_engine_class.return_value = mock_engine_instance

            # Execute the command
            result = runner.invoke(app, ["backtest", "AAPL", "--strategy", "rsi"])

            # Verify the exit code and output
            assert result.exit_code == 1
            assert "Error backtesting: Simulated backtest error" in result.stdout
