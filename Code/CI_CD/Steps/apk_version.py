"""Plan the APK version before invoking Gradle and verify it afterwards with aapt2."""
import argparse
import re


def apk_version(release: str, build: str | None = None, published: bool = False) -> tuple[str, int]:
    if not re.fullmatch(r"(?:0|[1-9][0-9]?)(?:\.(?:0|[1-9][0-9]?)){2}", release):
        raise ValueError(f"Expected tatmain.version with three numbers from 0 to 99, got {release!r}")
    major, minor, patch = map(int, release.split("."))
    ordinal = major * 10_000 + minor * 100 + patch
    code = ordinal * 10_000
    name = release
    if build is not None:
        if not re.fullmatch("[1-9][0-9]{0,3}", build):
            raise ValueError(f"Expected an APK workflow number from 1 to 9999, got {build!r}")
        # After publication, keep building above the installed release until a new target is chosen.
        if published:
            ordinal += 1
        name = f"{ordinal // 10000}.{ordinal // 100 % 100}.{ordinal % 100}-dev.{build}"
        code = (ordinal - 1) * 10_000 + int(build)
    elif published:
        raise ValueError("--after-release requires --dev-build")
    if not 1 <= code <= 2_100_000_000:
        raise ValueError(f"Android version code {code} for {name} is outside the Play range")
    return name, code


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("release")
    parser.add_argument("--dev-build", required=True)
    parser.add_argument("--after-release", action="store_true")
    args = parser.parse_args()
    print(apk_version(args.release, args.dev_build, args.after_release)[0])
