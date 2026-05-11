## 2024-05-11 - CLI Visual Feedback Learning
**Learning:** Using `console.status` inside a context manager (`with console.status(...)`) is highly effective for visual feedback during long-running tasks, replacing static print outputs for a more engaging UX in the CLI.
**Action:** Always prefer animated status spinners via `rich` over static print statements for operations that perform network calls or expensive computations.
