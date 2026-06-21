## 2024-05-18 - Missing Utility Function Blocks UI Verification
**Learning:** In Next.js projects using Tailwind, missing utility files like `lib/utils.ts` (containing the `cn` class merger) can completely block development server rendering (causing 500 errors), even if unit tests pass or only report it as a warning/missing import.
**Action:** When setting up isolated UI verification routes that depend on shared components, ensure core utility files they depend on actually exist or temporarily mock them, as Next.js compilation is strict about these imports.
