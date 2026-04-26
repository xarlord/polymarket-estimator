## 2024-04-26 - Add visual feedback for network operations

**Learning:** CLI applications can feel frozen to users during network operations or long-running computations. Adding a loading spinner significantly improves the user experience by providing immediate feedback. For this Typer app, the `rich.console.status` context manager provides an easy and elegant way to achieve this.

**Action:** When adding new commands that fetch data or perform heavy computation, wrap the core logic in `with console.status("[yellow]Loading message...[/yellow]"):` instead of just printing a static loading string.
