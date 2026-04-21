## 2024-04-21 - Visual feedback for CLI async operations
**Learning:** For a CLI app running network or database operations synchronously, users might think the app is frozen if there is no feedback. `rich`'s `console.status` provides an excellent, easy-to-use loading spinner.
**Action:** Use `with console.status("Message"):` as a wrapper around potentially long-running async operations (like data fetching) instead of just logging "Doing X..." and letting the terminal sit idle.
