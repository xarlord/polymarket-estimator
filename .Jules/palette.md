## 2025-01-20 - Ensure exact label text targeting in tests when multiple elements share partial match keywords
**Learning:** Testing library queries like `getByLabelText(/password/i)` can fail when multiple elements share a word in their ARIA labels (e.g. an input with "Password" and a toggle button with "Show password").
**Action:** When adding more descriptive ARIA labels to toggle buttons near their input fields, consider updating tests to use exact regex boundaries like `getByLabelText(/^Password$/i)` to explicitly target the intended element.
