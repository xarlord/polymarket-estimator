## 2026-05-15 - Focus State Accessibility in Custom Components
**Learning:** Custom interactive elements (like the Portfolio PositionCard) implemented with just a 'div' and 'onClick' lack native keyboard focus states, making them invisible to keyboard-only users navigating the interface.
**Action:** When implementing custom cards or rows that act as buttons, always apply role=button, tabIndex=0, and a keyboard event handler for Enter and Space to mimic native button functionality and ensure accessibility.
