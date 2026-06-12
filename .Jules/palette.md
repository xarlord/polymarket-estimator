## 2026-06-12 - Form Validation Accessibility with react-hook-form
**Learning:** When using `react-hook-form` in this app, validation error messages are often rendered conditionally without proper ARIA linkages, causing screen readers to miss validation failures.
**Action:** Always ensure inputs have `aria-invalid` and `aria-describedby` linked to the error message's `id`, and add `role="alert"` to the error messages and general submission error blocks. Also, ensure inputs with errors have distinct focus states (e.g., `focus:ring-destructive`).
