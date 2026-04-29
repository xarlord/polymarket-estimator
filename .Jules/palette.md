## 2025-02-23 - CLI Loading Spinners Provide Crucial Feedback
**Learning:** In terminal-based CLI applications, especially those doing network calls to APIs like yfinance, the lack of loading indicators leaves users wondering if the app has frozen. Web-style async visual feedback is just as necessary in terminal UIs.
**Action:** Use rich library context managers (e.g. `with console.status("...", spinner="dots"):`) around synchronous, long-running data fetch and processing calls to provide an intuitive "working" state that disappears elegantly upon completion.
