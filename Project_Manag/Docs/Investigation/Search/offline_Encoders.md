# Offline encoders and EdgeVDB

The [study tools](../../../../Code/Development/Search_Investigation/Offline_Encoders/) run outside the app. Results, methodology and limits live in `Installations` at `Project_Manag/Docs/Investigation/Search/Quran/linker_Quran.md`. These scripts run on Linux. Only the two ARM64 executables and their temporary inputs run on the phone. No APK, service or change to a phone setting is needed.

## Inputs

Use the [repository map](../../Setup/internal_Repo_Paths.md) for `Installations`, `Unfair_Code` and `Quran_Resources`. Resolve `13_Answer_Lookup` through the Installations map. Set shell variables `installations`, `unfair`, `assets` and `lookup` to those roots. Use a disposable checkout of EdgeVDB as described in the Installations reference list. The [November probe](shared_Meilisearch.md) supplies the frozen compact model and original help vectors. The `compact` arm alone can recreate them with the pinned inputs in `13_Answer_Lookup`. Set `checked` to the directory containing its `compact.onnx` and `compact.json`.

A clean run needs a fresh Scratch folder. The Python environment and download cache belong inside it. The Android archive and models are pinned. The compressed E5 model is the stripped encoder. Never substitute the site's fitted bundle.

```bash
tools=Code/Development/Search_Investigation/Offline_Encoders
work=$(mktemp -d Scratch/Investigation/Search/offline-XXXXXXXX)
export UV_CACHE_DIR="$work/uv-cache" OPENBLAS_NUM_THREADS=1
original="$unfair/Local_State/Hindsight_Trial/Models/HuggingFace/hub/models--intfloat--multilingual-e5-small/snapshots/614241f622f53c4eeff9890bdc4f31cfecc418b3"
uv venv --python 3.12 "$work/Runtime"
py="$work/Runtime/bin/python"
uv pip install --python "$py" numpy==2.5.5 onnxruntime==1.32.0 tokenizers==0.23.3 sentencepiece==0.2.1
uv run --no-project --python "$py" "$tools/prepare.py" "$work" "$original" "$checked/compact.onnx" "$lookup/Cache/Study/shallow11e/sentencepiece.model"
uv run --no-project --python "$py" "$tools/scale.py" "$checked/compact.json" "$work/Edge" > "$work/compact_scale.json"
bash "$tools/build.sh" "$installations/Repos/Search/edgevdb" "$work" "$HOME/Progs/Android/ndk/29.0.13846066"
```

## Local comparison

The [text boundary](../../Decisions/quran_Text_Boundary.md) governs the read-only run. Use the existing asset checker before and after the study. Investigate discrepancies without changing any source or manifest. The comparison checks the three selected files against their existing entries and requires read-only originals, the exact source IDs and matching references. The only persisted output from translation retrieval is numerical. No translation, token sequence or vector is written to a report or sent to the phone.

```bash
for name in compact bekko original; do
  taskset -c 3 uv run --no-project --python "$py" "$tools/help.py" "$work/inputs.json" "$name" "$work/Help"
done
for n in 6236 24944 49888; do
  (cd "$work/Edge" && taskset -c 0 ./edge build "$n" > "linux-$n.json")
done
uv run --no-project --python "$py" "$tools/alignment.py" "$assets" "$work/inputs.json" "$work/alignment.json" "$work/reference_index.so"
```

## Phone and archive

Check the attached phone with the `app-skills` workflow. Set `serial` to the selected device. Each run creates a private temporary directory under `/data/local/tmp`, removes it in a finally block and records the path in `cleanup.txt`. A disconnect can prevent cleanup. Confirm each created path has a removal record.

```bash
for mode in encoder edge; do
  uv run --no-project --python "$py" "$tools/phone.py" "$work" --device "$serial" --mode "$mode"
done
uv run --no-project --python "$py" "$tools/report.py" "$work" "$work/results.json"
```

Archive only the reviewed numeric report as a new dated snapshot in Installations. Check its checksum there before removing the run directory and any temporary checkout obtained for this run. Preserve existing reference inputs and unrelated caches. Use the investigation's main Python environment for the project type check, since the isolated environment omits unrelated engine packages.
