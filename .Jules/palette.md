## 2026-04-25 - Add CLI Loading Spinners
**Learning:** Users lack feedback during long-running network requests in the CLI, causing uncertainty if the command hung. Adding a `rich.console.status` spinner provides clear, immediate visual feedback that work is happening.
**Action:** Always wrap network requests or long-running computations in CLI tools with a status spinner or progress bar.
