
## 2024-07-01 - Form Validation ARIA Associations
**Learning:** For React Hook Form implementations, relying solely on CSS border color changes (like `border-destructive`) for error states is insufficient for screen readers. Error message paragraphs must be explicitly linked to their corresponding input fields using `aria-describedby` on the input and `id` on the error message to announce the specific error when the field is focused.
**Action:** When adding validation errors to forms, always implement the triad: `aria-invalid={true}` on the input, `aria-describedby="[error-id]"` pointing to the message, and `role="alert"` with the matching `id` on the message container itself.
