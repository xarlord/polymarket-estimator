## 2024-05-09 - Interactive Divs Missing Keyboard Support
**Learning:** In the polymarket-estimator/frontend-next codebase, several interactive elements (like the market cards in WatchlistSection) were built using `div` tags with `onClick` handlers but lacked keyboard accessibility.
**Action:** When adding or modifying interactive non-button elements, ensure they include `role="button"`, `tabIndex={0}`, and an `onKeyDown` handler to support Enter and Space keys for screen reader and keyboard-only users.
