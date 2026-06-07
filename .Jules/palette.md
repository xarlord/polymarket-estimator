## 2024-06-07 - Explicit Error Linking in Forms
**Learning:** React Hook Form error messages inside the Next.js/Tailwind stack lack native a11y links.
**Action:** When working on `SignInForm` (and forms in general), explicitly add `aria-invalid`, `aria-describedby` mapping to an error `id`, and `role="alert"`. Visually distinguish these fields with error focus rings (`focus:ring-destructive`). Ensure toggle button labels are explicit (e.g., "Show password").
