# MySplits Changelog

## v1.12 (2026-12-06)

### New Features
- **Activity Log** — Immutable audit trail in Activity tab: expense add/edit/delete and member add/edit/delete/join entries, grouped by date. Edited/deleted entries are marked superseded with strikethrough.
- **Push notifications** — Status bar notification for every activity (expense add/edit/delete, member add/edit/delete/join). Opens app on tap.
- **App update checker** — "Check for app update" in Account tab checks Firebase remote config and shows "Update available" or "App is up to date" snackbar.

### Changes
- **Edit expense** — Opens Add Expense dialog pre-filled with existing data; saving deletes old entry and creates new one preserving its timestamp (original timestamp never changes).
- **Delete expense** — Confirmation dialog ("Remove expense? This cannot be undone"). Deletion logged as activity log entry.
- **Member management** — Swipe-to-delete members with confirmation dialog in both Group Details screen and Friends tab.
- **Members survive group deletion** — Member groupId is nullable with ON DELETE SET_NULL; members are not deleted when a group is deleted.
- **Auto-claim ownership** — When making a group online, user's registered account name is claimed as their owned member in that group.
- **Duplicate ownership prevented** — Choose Self dialog filters out already-owned members; Friends tab shows "Owned" badge for owned members.
- **Bottom bar theming** — Bottom navigation now follows active light/dark theme (was stuck in light).
- **Calendar/Time picker** — Add Expense date option uses Material 3 DatePicker → TimePicker flow instead of stepper.
- **App icon** — Replaced with new receipt-graphic adaptive icon (all densities).

### Fixes
- Version number discrepancy (account screen now shows v1.12).
- Race condition where new group member appeared before self-ownership was set (caused duplicate "You" entries in Friends tab).
- Desugaring enabled for `java.time` on minSdk 24.
- `@Keep` annotations on all Room entities and Firebase data models to prevent R8 stripping.

### Version
- versionCode = 12, versionName = "1.12"
