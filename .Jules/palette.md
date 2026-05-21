## 2024-05-21 - Clickable Divs Missing Keyboard Support
**Learning:** Found a common pattern in the React codebase where interactive container elements (`div`s with `onClick` handlers) lacked keyboard accessibility, preventing keyboard-only users from interacting with them.
**Action:** When converting static layout items (like a notification card) into interactive elements by adding `onClick`, always include `role="button"`, `tabIndex={0}`, an `onKeyDown` handler for 'Enter' and 'Space', and `focus-visible` styles to ensure it behaves semantically like a button.
