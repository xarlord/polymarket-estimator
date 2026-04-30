## 2024-05-19 - Added Loading Spinners to CLI Commands
**Learning:** A CLI application can significantly benefit from visual feedback during long-running operations. The `rich` library's `console.status` provides an elegant and easy-to-implement loading spinner, which replaces static "Analyzing..." or "Fetching..." text. This reassures users that the process hasn't hung.
**Action:** Always wrap data fetching or other time-consuming operations in a `rich` `console.status` block to improve the perceived performance and UX of the CLI tool.
