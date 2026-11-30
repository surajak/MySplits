## Agent skills

### Issue tracker

Issues and specs live in GitHub Issues for `surajak/MySplits`. See `docs/agents/issue-tracker.md`.

### Triage labels

Use the five canonical triage labels. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one root `GLOSSARY.md` plus `docs/adr/`. See `docs/agents/domain.md`.

### Designing UI, Layout Instructions

 Before editing any component of UI, visuals, Layout, compulsory read and follow `docs/agents/DESIGN_SYSTEM.md`.

### Push Policy

Do **not** commit or push to GitHub without explicit user approval.

- Run builds locally as needed (`.\gradlew.bat assembleDebug`).
- When local build successes, ask user for commit and git push. 
- Commit only when explicitly told to commit.
- Push only when explicitly told to push.
- Always ask the user before any `git push` operation.

### Delete policy
 - confirm from user before deleting anything
 - If something lost, pull it back from Git latest pushed file, try building with this file, if failed ask user before rebuilding complete file.
