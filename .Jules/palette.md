## 2024-05-18 - Adding visual feedback to long CLI tasks
**Learning:** For Python CLI tools, users strongly benefit from visual feedback during slow network operations (like fetching market data).
**Action:** Consistently use `rich.console.status()` context managers around network requests in Typer/Rich CLIs.
