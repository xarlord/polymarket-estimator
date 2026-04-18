## 2024-05-14 - Add loading spinners for CLI commands
**Learning:** CLI tools often lack visual feedback during async operations like fetching market data over the network, leaving users wondering if the app froze.
**Action:** Adding small `console.status` loaders (`rich` library) creates a smooth, reassuring UX while waiting. Always implement loaders for commands that make network requests or run long computations.
