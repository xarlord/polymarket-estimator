## 2024-05-20 - CLI Async Status Spinners
**Learning:** For command line interfaces (CLIs), static `print` messages for async network requests or long-running operations can clutter the screen. Using a status spinner like `rich` library`s `console.status` provides essential visual feedback that something is loading and automatically cleans itself up when finished, making the UX much cleaner and intuitive.
**Action:** Use `console.status` (or equivalent status spinner) instead of standard print statements for all CLI tasks that involve network requests or other delayed processing.
