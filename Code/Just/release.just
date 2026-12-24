# Every build of Tatmain for readers and testers starts here by hand, on the one building machine (Project_Manag/Docs/Release/build_A_Release.md).
signed := 'fnox exec -c Code/Secrets/app_signing.toml --'

[doc('Build the numbered version of the pushed main as a private draft on GitHub.')]
[group('release')]
release-apk:
    {{ signed }} Code/CI_CD/Steps/release_apk.sh release

[doc('Make the numbered draft public. Only on the owner’s word.')]
[confirm('Publish the draft for everybody? (y/N)')]
[group('release')]
release-publish:
    Code/CI_CD/Steps/publish_release.sh

[doc('Replace the public test version (Latest build) with the pushed main.')]
[group('release')]
test-apk:
    {{ signed }} Code/CI_CD/Steps/release_apk.sh test

[doc('Build the working tree, signed, for the owner’s own phone. Published nowhere.')]
[group('release')]
phone-apk:
    {{ signed }} Code/CI_CD/Steps/phone_build.sh
