# Device workflows across the Android skills

The vault’s `Mobile_Skills` group holds the shared Android workflows. The [app-skills override](../../Setup/App_Skills/linker_App_Skills.md) holds project rules.

| Job | Where to start | What matters |
| --- | --- | --- |
| Tap, hold or type | `app-skills` → Drive an Android device | A Compose row can own the gesture while its child supplies the label. System navigation can have the same words. |
| Install once or follow edits | `app-skills` → Checked Android updates | Verify the user, signer, version and installed bytes. The [audio inventory](../../Setup/App_Skills/Device_Checks/linker_Device_Checks.md) adds a separate data check. |
| Share a machine | `app-skills` → Emulator sessions and [test runner](../../Setup/testing.md) | Serials can be reused. A wrapper can exit before its worker. Cleanup belongs to the session. |
| Change the launcher | `mobile-app-quality` → Launch and app identity and [our checks](../../Decisions/Mobile_App_Quality/linker_Mobile_App_Quality.md#proof) | A package-only launch failed on Samsung while the enabled alias opened. Check existing pins and notifications separately. |
| Inspect the raw layout | `android-cli` → Common device loop | The CLI owns its syntax. The project workflow lives in `app-skills`. |
