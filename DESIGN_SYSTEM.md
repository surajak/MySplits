Android Design System



Framework: Kotlin + Jetpack Compose

Design language: Material 3 Expressive

Themes: Light and Dark

Purpose: Maintain a consistent, modern and reusable visual design across the entire application.



\---



1\. Core Design Principles



Every screen must follow these principles:



1\. Consistency: Use the same colours, typography, spacing and component styles throughout the application.

2\. Reusability: Create shared components instead of independently designing each screen.

3\. Simplicity: Avoid unnecessary decoration, visual clutter and inconsistent styling.

4\. Accessibility: Maintain readable text, sufficient contrast and comfortable touch targets.

5\. Responsiveness: Support different Android screen sizes and orientations.

6\. Material 3: Follow Material 3 Expressive design principles and conventions.



2\. Colour System



All colours must be centrally defined. Never hardcode colours directly inside individual screens.



Use Material 3 "ColorScheme" and semantic colour roles.



Light Theme



\- Primary: Main brand colour.

\- OnPrimary: Text and icons displayed on primary.

\- Secondary: Supporting accent colour.

\- Tertiary: Additional accent colour.

\- Background: Main application background.

\- Surface: Cards, sheets and containers.

\- SurfaceVariant: Secondary surface areas.

\- Error: Error and destructive states.

\- Outline: Borders and dividers.



Dark Theme



Provide a separately configured dark colour scheme.



\- Use dark surfaces instead of pure black by default.

\- Maintain readable text contrast.

\- Use appropriate primary and secondary colours.

\- Avoid excessively bright accent colours.

\- Ensure cards and dialogs remain visually distinguishable.



Colour Rules



\- Use semantic Material 3 colour roles.

\- Do not create arbitrary colours inside screens.

\- Use the same colour roles across all components.

\- Support system light/dark theme preferences.

\- Keep colour definitions in a central theme package.



3\. Typography



Use Material 3 typography styles consistently.



Usage| Typography

Large screen title| Headline Large

Screen heading| Headline Small

Section heading| Title Large

Card heading| Title Medium

Normal content| Body Large

Supporting text| Body Medium

Captions| Body Small

Buttons| Label Large



Rules:



\- Maintain a clear text hierarchy.

\- Avoid unnecessary font variations.

\- Use consistent font weights.

\- Prevent text clipping and overflow.

\- Prefer scalable text sizes.



4\. Layout and Spacing



Use a consistent spacing scale throughout the application.



Token| Value

Extra small| 4 dp

Small| 8 dp

Medium| 12 dp

Standard| 16 dp

Large| 24 dp

Extra large| 32 dp

XXL| 48 dp



Rules:



\- Use 16 dp as the default horizontal screen padding.

\- Maintain consistent spacing between sections.

\- Align related components.

\- Avoid arbitrary spacing values.

\- Use system insets and edge-to-edge layout correctly.

\- Use scrollable layouts when content exceeds screen height.



5\. Shapes and Corners



Use consistent Material 3 shapes.



\- Small components: Small shape.

\- Buttons and text fields: Medium shape.

\- Cards: Medium or Large shape.

\- Dialogs and bottom sheets: Extra Large shape.

\- Circular elements: Fully rounded shape.



Avoid mixing unrelated corner radii.



6\. Components



Create reusable components in a shared UI package.



Recommended components:



\- PrimaryButton

\- SecondaryButton

\- OutlinedButton

\- AppCard

\- SectionHeader

\- AppTextField

\- SearchBar

\- AppTopBar

\- BottomNavigation

\- EmptyState

\- LoadingIndicator

\- ErrorMessage

\- ConfirmationDialog



Rules:



\- Use Material 3 components wherever appropriate.

\- Customize components through shared styles and theme definitions.

\- Avoid duplicating component implementations.

\- Maintain consistent interaction states.

\- Provide appropriate disabled, pressed, focused and error states.



7\. Icons and Visual Assets



\- Use Material Symbols or a consistent icon library.

\- Keep icon sizes consistent.

\- Use vector assets wherever practical.

\- Avoid mixing unrelated icon styles.

\- Use illustrations only when they improve understanding.

\- Maintain consistent image aspect ratios and corner treatments.



8\. Screen Structure



Use a consistent screen hierarchy:



1\. System status/navigation areas.

2\. Top app bar where required.

3\. Main content.

4\. Supporting actions.

5\. Bottom navigation where appropriate.



Rules:



\- Keep navigation placement consistent.

\- Use clear section headings.

\- Maintain predictable screen margins.

\- Avoid unnecessary nested cards.

\- Keep primary actions easy to locate.

\- Ensure important content is not hidden behind system bars.



9\. Theme Architecture



Organize theme definitions centrally.



Suggested package:



"ui/theme/"



\- Color.kt

\- Theme.kt

\- Type.kt

\- Shape.kt

\- Spacing.kt



Use a centralized theme provider for all screens.



Every screen and reusable component must respect the active theme.



Do not duplicate theme definitions in individual screens.



10\. Compose Architecture



Suggested structure:



"ui/components/" — Shared reusable components.



"ui/screens/" — Individual application screens.



"ui/theme/" — Colors, typography, shapes and theme configuration.



"navigation/" — Application navigation.



Keep business logic separate from visual components where practical.



Use Material 3 Compose APIs and current stable dependencies compatible with the project.



11\. Consistency Checklist



Before completing any screen, verify:



\- \[ ] Correct light and dark theme colours.

\- \[ ] Consistent typography hierarchy.

\- \[ ] Consistent screen padding.

\- \[ ] Consistent spacing between elements.

\- \[ ] Consistent corner radii.

\- \[ ] Reusable components used where appropriate.

\- \[ ] Icons follow one visual style.

\- \[ ] Buttons have consistent sizes and states.

\- \[ ] Text is readable and does not overflow.

\- \[ ] Layout works on different screen sizes.

\- \[ ] Accessibility and touch targets are considered.



12\. Instructions for AI Coding Tools



When modifying or creating UI:



1\. Read this design system before implementing UI.

2\. Follow these rules for every new screen and component.

3\. Reuse existing components instead of creating duplicates.

4\. Never introduce arbitrary colours or inconsistent spacing.

5\. Update shared theme definitions when new design tokens are required.

6\. Ensure both light and dark themes work.

7\. Preserve existing project architecture and functionality.

8\. Do not make unrelated visual changes.

9\. Check other screens for consistency when changing shared components.

10\. If a design decision is not specified, choose the option most consistent with Material 3 Expressive.



Final rule: Every screen must look like part of the same application, not like an independently designed page.

