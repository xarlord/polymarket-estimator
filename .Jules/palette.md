## 2024-05-06 - Next.js Missing Utility
**Learning:** Legacy Next.js codebases may be missing core utility files (like `lib/utils.ts` for `cn`) which breaks component tests.
**Action:** When working in `frontend-next`, verify that `lib/utils.ts` (with `clsx` and `tailwind-merge`) exists before running tests; add it if missing to fix out-of-the-box test failures.
