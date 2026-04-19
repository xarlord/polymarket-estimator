## 2024-05-24 - CLI Loading Spinners
**Learning:** For Python CLI tools using the `rich` library, replacing static "loading..." print statements with `console.status` provides a massive perceived performance boost during long-running network requests or data analysis. It clearly communicates to the user that the app is actively working and hasn't hung.
**Action:** Always check for long-running synchronous operations in CLIs (like fetching data from APIs) and wrap them in a `rich` status spinner or progress bar.
