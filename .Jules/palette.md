## 2024-06-10 - Form Accessibility and Error Binding
**Learning:** `react-hook-form` components often lack proper accessibility bindings between input fields and error messages by default. Explicitly adding `aria-invalid`, `aria-describedby`, and setting `role="alert"` on error text dramatically improves screen reader experience.
**Action:** Always verify form inputs explicitly connect to their error state descriptions using `aria-describedby` when utilizing validation libraries.
