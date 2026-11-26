# Security notes

## Incident

Old commits contained:

- `app/build/**` generated resources with the Firebase API key, project ID, app ID, and Storage bucket.
- Debug and release APK files with the same values embedded.
- A build workflow that injected `google-services.json` via shell interpolation.

Git history was rewritten to remove those paths. Collaborators must re-clone the repository.

## Actions you must take in Firebase

1. Open Firebase console > Project settings > General > Your apps.
2. Delete the exposed Android app or rotate its API key restrictions.
3. Replace the GitHub Actions secret `GOOGLE_SERVICES_JSON` with the new config.
4. Enable **Anonymous** sign-in in Authentication > Sign-in method.
5. Open Realtime Database > Rules and paste `firebase/database.rules.json`.
6. Publish the rules.
7. Check Realtime Database > Data. Delete test groups created before the rules were applied.

Firebase client API keys are not server secrets, but a rotated key plus restricted rules limits abuse.
If you ever committed a service-account JSON or a signing keystore, revoke that credential and generate a new one.

## What the rules do

- Anonymous sign-in is required for every read and write.
- Clients cannot list all groups.
- A join lookup is allowed only with an exact six-character `joinCode` query.
- A group is readable and writable only by its direct `remoteId` path.
- Writes must contain a six-character uppercase `joinCode`.

The join code is a bearer token. Anyone who has it can read and write that group. Share it only with intended members.
For stronger privacy, add real user accounts and a per-group member allowlist in database rules.

Deleting a group in the app removes it only from that device. Delete the shared copy in Realtime Database > Data when the group is no longer needed.

## Repo hygiene

- `google-services.json`, keystores, private keys, and APKs are ignored.
- CI injects the Firebase config from an environment variable, not from inline shell text.
- Logs no longer print join codes or remote IDs.

## Report a issue

Open a GitHub issue or contact the maintainer privately with details. Do not paste live credentials into issues.
