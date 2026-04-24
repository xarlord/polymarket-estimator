## 2026-04-24 - CLI Loading Spinners
**Learning:** Terminal applications greatly benefit from immediate visual feedback during blocking operations (like network requests). Users can perceive CLI apps as "frozen" if there's no feedback.
**Action:** Always wrap long-running synchronous code (especially data fetching) in `rich.console.status` contexts to show an animated spinner.
