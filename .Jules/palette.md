## 2024-06-26 - Form Validation Accessibility
**Learning:** Adding `aria-invalid` and `aria-describedby` directly linking to error messages with `role="alert"` is critical for ensuring screen readers announce form errors in context, rather than just visually conveying them with border colors.
**Action:** Always ensure react-hook-form inputs explicitly link to their error messages using `aria-describedby` and `id`, and ensure error messages possess `role="alert"`.
