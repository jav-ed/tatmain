"""Build a minimal installed instrumentation APK without changing application Gradle modules."""
import os
import json
from pathlib import Path
import secrets
import shutil
import tomllib
import zipfile

from context import ROOT, HERE, REPO, BASE, SDK, read, write, run, sha, verify_base, compilation_guard
from environment import profile
from compressed import decoder as xz_decoder
from brotli import decoder as brotli_decoder


def build_apk(output=ROOT, shrink="d8", wait_seconds=60, release=False):
    verify_base(BASE)
    pack = read(output / "pack-build.json")
    if sha(output / "pack-public.der") != pack["public_key_sha256"]:
        raise RuntimeError("Pack trust key changed; prepare the pack again")
    manifest = read(output / "Serve/good/manifest.json")
    if sha(output / "Serve/good/manifest.json") != pack["manifest_sha256"] or manifest["abi"] not in ("x86_64", "arm64-v8a"):
        raise RuntimeError("Pack manifest changed or has an unsupported host ABI")
    if release and (shrink != "r8" or pack["protocol"] != 3):
        raise RuntimeError("Release validation requires the R8/Brotli protocol-3 host")
    build = read(BASE / "comparison-build.json")
    state = read(BASE / "Base/build.json")
    runtime = list(map(Path, build["runtime"]))
    transport = "xz" if output == ROOT else pack["transport"]
    if transport not in ("xz", "brotli") or shrink not in ("d8", "r8"):
        raise RuntimeError("Probe build requires an explicit supported decoder and D8/R8 mode")
    decoder_jar, dependency = (xz_decoder if transport == "xz" else brotli_decoder)()
    kotlin = state["kotlin"]
    compiler = [profile.jar("org.jetbrains.kotlin", name, kotlin) for name in (
        "kotlin-compiler-embeddable", "kotlin-script-runtime", "kotlin-daemon-embeddable", "kotlin-build-tools-api")]
    compiler += [runtime[0], runtime[2], profile.jar("org.jetbrains.kotlin", "kotlin-reflect", "1.6.10"),
                 profile.jar("org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.8.0")]
    platform = Path(SDK) / "platforms/android-37.0/android.jar"
    tools = Path(SDK) / "build-tools/36.0.0"
    versions = tomllib.loads((REPO / "gradle/libs.versions.toml").read_text())["versions"]
    # AGP embeds its matching D8/R8; the SDK build-tools JAR predates this project's Kotlin metadata.
    dex_tool = profile.jar("com.android.tools.build", "builder", versions["agp"])
    folder = output / "Apk"
    if folder.exists():
        shutil.rmtree(folder)
    assets = folder / "assets"
    assets.mkdir(parents=True)
    shutil.copytree(BASE / "Base/corpus", assets / "corpus")
    for source in (BASE / "metadata.json", output / "pack-public.der"):
        shutil.copyfile(source, assets / source.name)
    expected = {}
    for backend in ("kotlin", "ranked"):
        rows = [json.loads(line) for line in (BASE / f"android-0-{backend}.jsonl").read_text().splitlines()]
        expected[backend] = {row["id"]: row["fingerprint"] for row in rows if row["kind"] == "case"}
        if len(expected[backend]) != 26:
            raise RuntimeError("Expected complete prior 26-case Android baseline")
    write(assets / "expected.json", expected)
    write(assets / "host.json", {"abi": manifest["abi"], "allow_loopback": not release, "debuggable": not release})
    adapter = HERE / "Android/Decoders" / ("Xz.kt" if transport == "xz" else "Brotli.kt")
    sources = [*sorted((HERE / "Android/Kotlin").glob("*.kt")), adapter]
    apk_manifest = HERE / "Android/AndroidManifest.xml"
    if release:
        sources += sorted((HERE / "Validation/Android").glob("*.kt"))
        apk_manifest = HERE / "Validation/Android/AndroidManifest.xml"
    jars = [folder / "probe.jar", BASE / "comparison.jar", BASE / "Base/profile.jar", *runtime, decoder_jar]
    with compilation_guard(wait_seconds):
        dex_version = run(["java", "-cp", dex_tool, f"com.android.tools.r8.{shrink.upper()}", "--version"]).stdout.strip()
        run(["java", "-Xmx768m", "-cp", os.pathsep.join(map(str, compiler)), "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
             "-no-stdlib", "-no-reflect", "-jvm-target", "1.8", "-classpath", os.pathsep.join(map(str, [platform, *jars[1:]])),
             "-d", jars[0], *sources], log=output / "compile-probe.log", timeout=240)
        dex = folder / "dex"; dex.mkdir()
        command = ["java", "-Xmx768m", "-cp", dex_tool, f"com.android.tools.r8.{shrink.upper()}",
                   "--release", "--min-api", "24", "--lib", platform, "--output", dex]
        if shrink == "r8":
            rules = folder / "rules.pro"
            # JNI/serialization and the decoder's computed reflection lookup retain their names.
            if release:
                shutil.copyfile(HERE / "Validation/Android/rules.pro", rules)
            else:
                rules.write_text("-keep class quran.** { *; }\n-keep class org.brotli.dec.DictionaryData { *; }\n"
                                 "-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault\n-dontobfuscate\n")
            command += ["--pg-conf", rules, "--pg-map-output", folder / "mapping.txt"]
        run([*command, *jars], log=output / "dex.log", timeout=240)
        if "error occurred when parsing kotlin metadata" in (output / "dex.log").read_text().lower():
            raise RuntimeError("D8/R8 does not support the Kotlin metadata; no valid packaging proof was produced")
        unsigned = folder / "unsigned.apk"
        run([tools / "aapt2", "link", "-I", platform, "--manifest", apk_manifest, "-A", assets,
             "-o", unsigned], log=output / "aapt.log", timeout=120)
        with zipfile.ZipFile(unsigned, "a", compression=zipfile.ZIP_DEFLATED) as archive:
            for path in sorted(dex.glob("*.dex")):
                archive.write(path, path.name)
        aligned = folder / "aligned.apk"
        run([tools / "zipalign", "-f", "4", unsigned, aligned])
        private = ROOT / "Private"
        password = private / "apk-password.txt"
        keystore = private / "probe.p12"
        if not password.exists():
            password.write_text(secrets.token_urlsafe(24)); os.chmod(password, 0o600)
        if not keystore.exists():
            run(["keytool", "-genkeypair", "-keystore", keystore, "-alias", "probe", "-keyalg", "EC", "-groupname", "secp256r1",
                 "-validity", "30", "-dname", "CN=Local delivery probe", "-storepass:file", password, "-keypass:file", password, "-noprompt"])
            os.chmod(keystore, 0o600)
        apk = folder / "probe.apk"
        run([tools / "apksigner", "sign", "--ks", keystore, "--ks-pass", f"file:{password}",
             "--out", apk, aligned], log=output / "apk-sign.log")
        run([tools / "apksigner", "verify", "--verbose", apk], log=output / "apk-verify.log")
    with zipfile.ZipFile(apk) as archive:
        names = archive.namelist()
        if any(name.startswith("lib/") or name.endswith((".so", ".jsonl", ".xz", ".br", ".gz", ".zst")) for name in names):
            raise RuntimeError("Base-only APK unexpectedly contains a native engine or derived data pack")
    badging = run([tools / "aapt2", "dump", "badging", apk]).stdout
    if ("application-debuggable" in badging) != (not release):
        raise RuntimeError("Compiled APK debuggability differs from the requested host mode")
    tracked = [*sources, apk_manifest, *sorted((HERE / "Tools").rglob("*.py")), HERE / "run.py", REPO / "gradle/libs.versions.toml"]
    if release:
        tracked += [HERE / "Validation/Android/rules.pro", *sorted((HERE / "Validation").rglob("*.py"))]
    write(output / "apk-build.json", {"apk_sha256": sha(apk), "apk_bytes": apk.stat().st_size, "native_payloads_in_apk": 0, "decoder": dependency,
          "public_key_sha256": pack["public_key_sha256"], "target_api": 37, "min_api": 24, "transport": transport, "shrinker": shrink,
          "decoder_adapter_sha256": sha(adapter), "r8_obfuscation": release, "abi": manifest["abi"], "debuggable": not release,
          "https_only": release, "test_instrumentation_present": True,
          "dex_compiler": {"agp": versions["agp"], "kotlin": versions["kotlin"], "version": dex_version, "jar_sha256": sha(dex_tool)},
          "source_sha256": {str(path.relative_to(REPO)): sha(path) for path in tracked},
          "core_jars_sha256": {path.name: sha(path) for path in jars[1:3]}, "expected_sha256": sha(assets / "expected.json")})
    print("Built signed base-only probe APK; ZIP inspected: no native libraries or derived pack")
