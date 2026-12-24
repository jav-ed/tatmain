# Signing key

The one key that signs every release of Tatmain, on GitHub and on Play (owner, 2026-12-11: one key for both channels, kept in fnox). Android updates an app only from an APK signed with the same key, so losing it means no installed copy can ever be updated again. Why one key for both channels: [Channels](channels.md).

## What it is

An RSA 4096 key in a PKCS12 keystore, alias `tatmain`, certificate `CN=Tatmain, O=javedab.com`, valid until 2054 (Play asks for a validity past 2033). Made 2026-12-11. Its certificate's SHA-256, which developer verification and the release script use (public, not a secret):

`61:E4:75:C0:65:17:6F:7E:DD:38:23:70:E8:34:EC:32:05:06:74:57:15:14:B5:C4:45:00:4C:8E:AC:B5:28:08`

## Where it lives

- `Code/Secrets/app_signing.toml` on the [building machine](build_A_Release.md#the-building-machine) (the laptop `cachyos-x8664` since 2026-12-24) and on javPc: fnox, age-encrypted to javPc, g12 and that laptop, with three keys: the keystore in base64, its password and the alias. Outside git, because the repository is public (`.gitignore`).
- Backups of the same encrypted file: `/home/jav/Backups/Tatmain_app_signing_2026-12-11.toml` on javPc and `~/Backups/Tatmain/app_signing_2026-12-11.toml` on g12. They are older: only javPc and g12 open them.
- **Another machine** gets the key by adding its age recipient on a machine that can already open the file, encrypting again and copying the encrypted file over. No value is ever shown.

Nothing else holds it. The release script and the [phone build](build_A_Release.md#see-it-on-the-phone-first) decode the keystore into a temporary file for one build and delete it afterwards. Never print a value, never copy the decoded keystore anywhere, never commit the file, encrypted or not (the `secrets` skill).

## Play

When the app is created in the Play Console, Play App Signing takes this key as our own (uploaded with Google's PEPK tool), so GitHub's and Play's copies update each other. The owner does that step himself.
