"""NASDAQ Trading Bot CLI - Main entry point."""

from typing import Optional

import typer
from rich.console import Console
from rich.panel import Panel
from rich.table import Table

from src.analysis.signals import SignalGenerator, SignalType
from src.backtest.engine import BacktestEngine
from src.backtest.metrics import format_metrics
from src.data.fetcher import MarketDataFetcher
from src.data.storage import Storage
from src.paper.trading import PaperTradingEngine

app = typer.Typer(
    name="nasbot",
    help="NASDAQ Trading Bot - Technical analysis and paper trading CLI",
    add_completion=False,
)

console = Console()


@app.command()
def analyze(
    ticker: str = typer.Argument(..., help="Stock ticker symbol (e.g., AAPL)"),
    period: str = typer.Option("1mo", "--period", "-p", help="Analysis period (1d, 5d, 1mo, 3mo, 6mo, 1y)"),
    indicators: str = typer.Option("rsi,macd,sma", "--indicators", help="Comma-separated indicators"),
    show_chart: bool = typer.Option(False, "--show-chart", help="Display price chart"),
):
    """Analyze a stock and get trading recommendations."""
    console.print(f"[yellow]Analyzing {ticker}...[/yellow]")

    try:
        fetcher = MarketDataFetcher()
        with console.status(f"[yellow]Fetching data for {ticker}...[/yellow]", spinner="dots"):
            df = fetcher.get_stock_data(ticker, period=period)

        if df.empty:
            console.print(f"[red]No data found for {ticker}[/red]")
            raise typer.Exit(1)

        signal_gen = SignalGenerator()
        with console.status(f"[yellow]Calculating indicators and signals...[/yellow]", spinner="dots"):
            signal = signal_gen.analyze_stock(ticker, df)

        # Display signal
        signal_color = {
            SignalType.BUY: "[green bold]",
            SignalType.SELL: "[red bold]",
            SignalType.HOLD: "[yellow bold]",
        }[signal.signal_type]

        console.print(f"\n{signal_color}{signal.signal_type.value.upper()} SIGNAL[/] for {ticker}")
        console.print(f"Price: ${signal.price:.2f}")
        console.print(f"Confidence: {signal.confidence * 100:.1f}%")
        console.print(f"Reason: {signal.reason}")

        # Display indicators
        console.print("\n[bold]Indicators:[/]")
        for name, value in signal.indicators.items():
            if value is not None:
                console.print(f"  {name}: {value:.2f}")

    except Exception as e:
        console.print(f"[red]Error analyzing {ticker}: {e}[/red]")
        raise typer.Exit(1)


@app.command()
def backtest(
    ticker: str = typer.Argument(..., help="Stock ticker symbol"),
    strategy: str = typer.Option(..., "--strategy", "-s", help="Strategy name (rsi, macd, sma_crossover)"),
    start: Optional[str] = typer.Option(None, "--start", "-S", help="Start date (YYYY-MM-DD)"),
    end: Optional[str] = typer.Option(None, "--end", "-E", help="End date (YYYY-MM-DD)"),
    initial: float = typer.Option(10000, "--initial", "-I", help="Initial capital"),
):
    """Backtest a strategy on historical data."""
    console.print(f"[yellow]Backtesting {strategy} strategy on {ticker}...[/yellow]")

    try:
        fetcher = MarketDataFetcher()

        # Determine period from dates
        if start and end:
            # For now, use a default period
            # TODO: Implement date range filtering
            period = "1y"
        else:
            period = "1y"

        with console.status(f"[yellow]Fetching historical data for {ticker}...[/yellow]", spinner="dots"):
            df = fetcher.get_stock_data(ticker, period=period)

        if df.empty:
            console.print(f"[red]No data found for {ticker}[/red]")
            raise typer.Exit(1)

        engine = BacktestEngine()
        with console.status(f"[yellow]Running backtest simulation...[/yellow]", spinner="dots"):
            result = engine.run(df, strategy, initial_capital=initial)

        # Display results
        console.print(f"\n[bold]Backtest Results: {strategy}[/]")
        console.print(f"Initial Capital: ${initial:,.2f}")
        console.print(f"Final Value: ${result.final_value:,.2f}")
        console.print(f"Total Return: {result.total_return * 100:.2f}%")
        console.print(f"Max Drawdown: {result.max_drawdown * 100:.2f}%")
        console.print(f"Win Rate: {result.win_rate * 100:.2f}%")
        console.print(f"Total Trades: {len(result.trades)}")

    except Exception as e:
        console.print(f"[red]Error backtesting: {e}[/red]")
        raise typer.Exit(1)


@app.command("paper-trade")
def paper_trade(
    balance: float = typer.Option(10000, "--balance", "-b", help="Starting balance"),
    duration: str = typer.Option("1d", "--duration", "-d", help="Trading duration (1d, 1w, 1m)"),
    strategy: str = typer.Option("rsi", "--strategy", "-s", help="Strategy to use"),
    ticker: str = typer.Option(..., "--ticker", "-t", help="Ticker to trade"),
):
    """Start paper trading with virtual money."""
    console.print(f"[yellow]Starting paper trading...[/yellow]")

    try:
        storage = Storage()
        engine = PaperTradingEngine(
            initial_balance=balance,
            strategy=strategy,
            storage=storage,
        )

        with console.status(f"[yellow]Initializing paper trading engine...[/yellow]", spinner="dots"):
            result = engine.start([ticker], duration=duration)

        console.print(f"\n[green]Paper trading started![/]")
        console.print(f"Ticker: {ticker}")
        console.print(f"Strategy: {strategy}")
        console.print(f"Initial Balance: ${balance:,.2f}")

        # Process the ticker once
        with console.status(f"[yellow]Processing initial signals for {ticker}...[/yellow]", spinner="dots"):
            signal_result = engine.process_ticker(ticker)
        if signal_result:
            console.print(f"\nSignal: {signal_result}")

        status = engine.get_status()
        console.print(f"\n[bold]Current Status:[/]")
        console.print(f"Cash: ${status['cash']:,.2f}")
        console.print(f"Total Value: ${status['total_value']:,.2f}")

    except Exception as e:
        console.print(f"[red]Error: {e}[/red]")
        raise typer.Exit(1)


@app.command()
def portfolio(
    show_history: bool = typer.Option(False, "--show-history", help="Show trade history"),
    export: Optional[str] = typer.Option(None, "--export", help="Export to CSV/JSON"),
):
    """Show current paper trading portfolio and performance."""
    console.print("[yellow]Portfolio Overview[/yellow]")

    try:
        storage = Storage()
        portfolio_data = storage.get_portfolio()

        if not portfolio_data:
            console.print("[yellow]No portfolio found. Start paper trading first.[/]")
            raise typer.Exit(0)

        # Display portfolio
        console.print(f"\nCash: ${portfolio_data['cash']:,.2f}")

        positions = portfolio_data.get("positions", [])
        if positions:
            table = Table(show_header=True, header_style="bold magenta")
            table.add_column("Ticker", style="cyan")
            table.add_column("Quantity", justify="right")
            table.add_column("Avg Cost", justify="right")
            table.add_column("Current Price", justify="right")
            table.add_column("Market Value", justify="right")

            for pos in positions:
                table.add_row(
                    pos["ticker"],
                    str(pos["quantity"]),
                    f"${pos['avg_cost']:.2f}",
                    f"${pos['current_price']:.2f}",
                    f"${pos['quantity'] * pos['current_price']:,.2f}",
                )

            console.print(table)

        # Show trade history if requested
        if show_history:
            trades = storage.get_trades()
            console.print(f"\n[bold]Trade History ({len(trades)} trades)[/]")

            history_table = Table(show_header=True, header_style="bold cyan")
            history_table.add_column("Time")
            history_table.add_column("Ticker")
            history_table.add_column("Action")
            history_table.add_column("Price")
            history_table.add_column("Quantity")

            for trade in trades[-10:]:  # Show last 10
                history_table.add_row(
                    trade["timestamp"][:19],
                    trade["ticker"],
                    trade["action"],
                    f"${trade['price']:.2f}",
                    str(trade["quantity"]),
                )

            console.print(history_table)

    except Exception as e:
        console.print(f"[red]Error loading portfolio: {e}[/red]")
        raise typer.Exit(1)


@app.command()
def watchlist(
    add: Optional[str] = typer.Option(None, "--add", "-a", help="Add ticker to watchlist"),
    remove: Optional[str] = typer.Option(None, "--remove", "-r", help="Remove ticker from watchlist"),
    list_watchlist: bool = typer.Option(True, "--list", help="Show current watchlist"),
):
    """Manage stocks watchlist."""
    try:
        storage = Storage()

        if add:
            if storage.add_watchlist(add):
                console.print(f"[green]Added {add} to watchlist[/green]")
            else:
                console.print(f"[yellow]{add} is already in watchlist[/yellow]")
        elif remove:
            if storage.remove_watchlist(remove):
                console.print(f"[red]Removed {remove} from watchlist[/red]")
            else:
                console.print(f"[yellow]{remove} not found in watchlist[/yellow]")

        if list_watchlist:
            watchlist = storage.get_watchlist()
            console.print(f"\n[bold]Watchlist ({len(watchlist)} stocks):[/]")
            if watchlist:
                for ticker in watchlist:
                    console.print(f"  {ticker}")
            else:
                console.print("[dim]No stocks in watchlist[/dim]")

    except Exception as e:
        console.print(f"[red]Error managing watchlist: {e}[/red]")


@app.command()
def market(
    gainers: bool = typer.Option(False, "--gainers", help="Show top gainers only"),
    losers: bool = typer.Option(False, "--losers", help="Show top losers only"),
    volume: bool = typer.Option(False, "--volume", help="Show by volume"),
):
    """Show overall NASDAQ market status and top movers."""
    console.print("[yellow]NASDAQ Market Overview[/yellow]")

    # Popular NASDAQ stocks
    popular_tickers = ["AAPL", "MSFT", "GOOGL", "AMZN", "NVDA", "TSLA", "META", "AMD"]

    try:
        fetcher = MarketDataFetcher()
        table = Table(show_header=True, header_style="bold magenta")
        table.add_column("Ticker", style="cyan")
        table.add_column("Price", justify="right")
        table.add_column("Change %", justify="right")

        with console.status("[yellow]Fetching market data for top tickers...[/yellow]", spinner="dots"):
            results = []
            for ticker in popular_tickers[:5]:  # Show top 5
                try:
                    info = fetcher.get_stock_info(ticker)
                    results.append((ticker, info))
                except Exception:
                    results.append((ticker, None))

        for ticker, info in results:
            if info is None:
                table.add_row(ticker, "N/A", "N/A")
                continue
            try:
                price = info.get("currentPrice") or info.get("regularMarketPrice")
                change_pct = info.get("previousClose") and (
                    ((price - info["previousClose"]) / info["previousClose"]) * 100
                    if price
                    else 0
                )

                if price:
                    change_str = f"{change_pct:+.2f}%" if change_pct else "N/A"
                    table.add_row(ticker, f"${price:.2f}", change_str)
            except Exception:
                table.add_row(ticker, "N/A", "N/A")

        console.print(table)
        console.print("\n[dim]* Data from Yahoo Finance via yfinance[/dim]")

    except Exception as e:
        console.print(f"[red]Error fetching market data: {e}[/red]")


@app.callback()
def main(
    version: bool = typer.Option(False, "--version", help="Show version and exit"),
):
    """NASDAQ Trading Bot - Technical analysis and paper trading CLI.

    [yellow]Disclaimer:[/] This tool is for educational purposes only.
    Trading stocks involves substantial risk. Past performance does not
    guarantee future results.
    """
    if version:
        console.print("nasbot v0.1.0")
        raise typer.Exit()


if __name__ == "__main__":
    app()
