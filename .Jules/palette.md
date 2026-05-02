## 2024-03-20 - Adding keyboard accessibility to custom clickable elements
**Learning:** `div` elements used as interactive cards (like `MarketCard`) require `role="button"`, `tabIndex={0}`, and an `onKeyDown` listener that responds to both `Enter` and ` ` (Space) to be fully accessible to keyboard users. For Space, it's critical to call `e.preventDefault()` to prevent the default page scrolling behavior.
**Action:** Always verify custom clickable elements have these accessibility attributes.
