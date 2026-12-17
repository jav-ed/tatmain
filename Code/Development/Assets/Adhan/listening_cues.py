"""Check the player alignment and verification key against Quran_Resources and optionally the published timing index."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import sys
from urllib.request import urlopen
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from assets_library import ASSETS_CODE
from Adhan.Timings import word_times

OUTPUT = Path(__file__).resolve().parents[4] / "shared/src/commonMain/composeResources/files/adhan/latin_spans.json"
SELECTION = ASSETS_CODE / "Adhan/Timings/publication.json"
PUBLIC = "https://assets.tatmain.javedab.com/adhan/timings/"


def fetch(name: str, limit: int) -> bytes:
    url = PUBLIC + name
    with urlopen(url, timeout=20) as response:
        payload = response.read(limit + 1)
        if response.status != 200 or response.url != url or len(payload) > limit:
            raise ValueError(f"{url}: expected a direct response of at most {limit} bytes")
        return payload


def verify_public(documents: list[dict]) -> None:
    raw = fetch("index.json", 65536)
    if sha256(raw).hexdigest() != json.loads(SELECTION.read_bytes())["index_sha256"]:
        raise ValueError(f"Public index differs from the selection in {SELECTION}")
    index = json.loads(raw)
    if index["release"] != json.loads(SELECTION.read_bytes())["release"]:
        raise ValueError("Unexpected release sequence")
    if (index["schema"], index["status"], index["time_base"], index["granularity"]) != (1, "draft", "original_file_ms", "word"):
        raise ValueError("Expected schema 1 draft word starts on the original recording clock")
    if index["license"] != json.loads(SELECTION.with_name("license.json").read_bytes()):
        raise ValueError("Published timing licence differs from the selected licence")
    entries = index["recordings"]
    if [e["id"] for e in entries] != [doc["recording"]["id"] for doc in documents]:
        raise ValueError("Published recording list differs from the selected adhan catalogue")
    for entry, doc in zip(entries, documents, strict=True):
        # Local exports have stable names. Published URLs identify the exact bytes.
        filename = f'{doc["recording"]["id"]}-v{doc["version"]}.json'
        if entry["version"] != doc["version"] or entry["file"] != f'{filename[:-5]}-{entry["sha256"]}.json':
            raise ValueError(f"{filename}: publication revision or filename mismatch")
        local = (ASSETS_CODE.parent / "Timings/Adhan" / filename).read_bytes()
        if sha256(local).hexdigest() != entry["sha256"]:
            raise ValueError(f"{filename}: fingerprint differs from the checked export")
        data = fetch(entry["file"], 65536)
        if (len(data) != entry["bytes"] or sha256(data).hexdigest() != entry["sha256"]
                or data != local or json.loads(data) != doc
                or len(doc["phrases"]) != entry["phrase_count"]
                or sum(len(p["word_starts_ms"]) for p in doc["phrases"]) != entry["word_start_count"]):
            raise ValueError(f"{filename}: published bytes, hash or counts disagree with the checked export")


def generate(live: bool) -> tuple[str, set[str]]:
    docs = [word_times.export(d, write=False) for d in word_times.checked_set(check_audio=False)]
    if live:
        verify_public(docs)
    _, latin = word_times.load_words()
    # Store only UTF-16 lengths. Both scripts are rendered from the existing imported wording.
    lengths = {key: [len(span.encode("utf-16-le")) // 2 for span in parts] for key, parts in latin.items()}
    occurrences = [p for doc in docs for p in doc["phrases"]]
    print(f'{len(docs)} recordings, {len(occurrences)} occurrences, {sum(len(p["word_starts_ms"]) for p in occurrences)} draft starts')
    return json.dumps(lengths, indent=2) + "\n", {doc["recording"]["id"] for doc in docs}


def check_apk(path: Path, pin: Path, ids: set[str]) -> None:
    with ZipFile(path) as apk:
        def entry(suffix):
            matches = [f for f in apk.infolist() if f.filename.endswith("/files/" + suffix)]
            if len(matches) != 1:
                raise ValueError(f"{path}: expected one {suffix}, got {len(matches)}")
            return matches[0]

        packaged = []
        for name in ("adhan.txt", "adhan_aladhan.txt"):
            rows = apk.read(entry("downloads/" + name)).decode().splitlines()
            packaged.extend(row.split("|")[0] for row in rows if row and not row.startswith("#"))
        if set(packaged) != ids or len(packaged) != len(ids):
            raise ValueError(f"{path}: packaged adhan catalogue differs from the timing selection")
        for name in apk.namelist():
            compressed = name.endswith(".json.br") and ("/adhan/" in name or any(
                Path(name).name.startswith(f"{voice}-v") for voice in ids))
            if compressed or name.endswith("/listening_cues.json") or (
                    name.endswith(".json") and b'"word_starts_ms"' in apk.read(name)):
                raise ValueError(f"{path}: unexpected bundled download {name}")
        if b"shalqar-2014" in apk.read(entry("adhan/phrase_times.json")):
            raise ValueError(f"{path}: withdrawn recording in phrase_times.json")
        waves = entry("adhan/waveforms.txt")
        envelopes = apk.read(waves)
        wave_ids = [line.split("|", 1)[0] for line in envelopes.decode().splitlines()]
        if set(wave_ids) != ids or len(wave_ids) != len(ids):
            raise ValueError(f"{path}: expected one waveform for each packaged recording")
        if envelopes != OUTPUT.with_name("waveforms.txt").read_bytes():
            raise ValueError(f"{path}: packaged waveforms differ from the measured file")
        print(f"Waveforms for {len(ids)} recordings: {waves.file_size} bytes, {waves.compress_size} in the APK")
        size = 0
        for source in (OUTPUT, pin):
            item = entry("adhan/" + source.name)
            if apk.read(item) != source.read_bytes():
                raise ValueError(f"{path}: packaged {source.name} differs from reviewed bytes")
            size += item.compress_size
        print(f"{len(ids)} voices, {size} packaged bytes of alignment and public key, no bundled word starts")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--live", action="store_true", help="Verify HTTPS index and each published file against Quran_Resources")
    parser.add_argument("--write", action="store_true", help="Refresh text alignment and the pinned public key after public verification")
    parser.add_argument("--apk", type=Path, help="Check packaged identities, alignment, pin and absence of bundled starts")
    args = parser.parse_args()
    content, voices = generate(args.live or args.write)
    key = (ASSETS_CODE / "Static_Hosting/timings-public.der").read_bytes()
    if sha256(key).hexdigest() != json.loads(SELECTION.read_bytes())["public_key_sha256"]:
        raise SystemExit("Local timing verification key differs from the reviewed pin")
    pin = OUTPUT.with_name("timings-public.der")
    if args.write:
        pin.write_bytes(key)
        OUTPUT.write_text(content)
    elif OUTPUT.read_text() != content or pin.read_bytes() != key:
        raise SystemExit("Player alignment or key disagrees with the versioned exports. Review before running --write.")
    if args.apk:
        check_apk(args.apk, pin, voices)
