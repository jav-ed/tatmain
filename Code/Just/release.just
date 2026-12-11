# Signed release APK of the pushed main as a DRAFT GitHub release (Project_Manag/Docs/Release/build_A_Release.md).
[group('release')]
release-apk:
    fnox exec -c Code/Secrets/app_signing.toml -- Code/CI_CD/Steps/release_apk.sh
