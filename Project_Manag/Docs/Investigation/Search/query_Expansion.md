# Repeating the Android keyword experiment

[Expansion tools](../../../../Code/Development/Search_Investigation/Topic_Search/Expansion/) run the generator on a phone and score retrieval on Linux. Installations owns the method, conclusions and numeric evidence at `Project_Manag/Docs/Investigation/Search/Quran/query_Expansion.md`. Keep the [source boundary](../../Decisions/quran_Text_Boundary.md) and [wording rules](../../Brand/honoring_The_Quran.md) in force. Only the locally authored research searches go to the generator. It has no access to translations, reference labels or the app.

## Prepare a private run

Follow [topic study setup](topic_Search.md) through creation of the three Bekko matrices, including the asset checks. Keep its fresh relative `work` path and `tools`, `py`, `assets`, `ram` and environment. Use [direct retrieval preparation](direct_Retrieval.md) for `installations`, the read-only Python 3.12 `torchpy` and just the three pinned intfloat/e5-small files under `$work/intfloat`. Omit the specialist and training files. Recreate the pinned temporary llama.cpp checkout from the Installations register at `Project_Manag/Docs/Setup/repos_List.md` in an unused directory.

```bash
expansion="$tools/Expansion"
ll="$installations/Repos/Search/llama-expansion-20261214"
evidence="$installations/Project_Manag/Docs/Investigation/Search/Quran/Evidence"
export HF_HOME="$PWD/$work/hf" HF_HUB_OFFLINE=1 TOKENIZERS_PARALLELISM=false
export OMP_NUM_THREADS=2 MKL_NUM_THREADS=2
site="$PWD/$work/env/lib/python3.12/site-packages"
echo "$ram" > "$work/bekkodir"
mktemp -d /dev/shm/tatmain-expand-XXXXXXXX > "$work/ramdir"
PYTHONPATH="$site" nice -n 10 uv run --no-project --python "$torchpy" "$expansion/matrix.py" "$work" "$(cat "$work/ramdir")" "$assets"
bash "$expansion/build.sh" "$ll" "$work" "$HOME/Progs/Android/ndk/29.0.13846066"
qmd=https://huggingface.co/tobil/qmd-query-expansion-0.6B-gguf/resolve/edddacb0ae2c1f70524b6af7c3849826897177a9
gemma=https://huggingface.co/second-state/gemma-3-270m-it-GGUF/resolve/5ac77b3c443cfd6ed0d1e3d83c2aaf2f72897c7d
curl -fsSL "$qmd/qmd-query-expansion-0.6B-q4_k_m.gguf" -o "$work/qmd.gguf"
curl -fsSL "$gemma/gemma-3-270m-it-Q4_K_M.gguf" -o "$work/gemma.gguf"
```

## Generate and score

Use one authorized ARM64 phone with dot product support. No screen, APK or settings change is needed. The native executable uses a 512-token context and three CPU threads. Each run checks the model hash locally and on the phone. It pushes only the executable, one GGUF and the authored prompts. The runner rejects invalid lists, missing rows and incomplete runs.

```bash
serial=$(adb -d get-serialno)
uv run --no-project --python "$py" "$expansion/phone.py" "$work" "$serial" qmd
uv run --no-project --python "$py" "$expansion/phone.py" "$work" "$serial" gemma
PYTHONPATH="$site" nice -n 10 uv run --no-project --python "$torchpy" "$expansion/score.py" "$work" "$assets" "$evidence" "$work/report.json"
```

The scorer checks the archived inputs, sampled matrix rows and baseline hits. Repeat the asset check and compare its output with the initial check. Preserve only a newly dated numeric report and digest in Installations. Never publish generated terms, private device identifiers or vectors.

## Cleanup

The phone runner removes its own temporary directory and checks absence before logging `Removed`. Verify every `Created` path in `$work/phone.log` has a matching removal. If a disconnect stopped cleanup, check the exact logged directory on that device after the process ends. After the archive checksum passes, remove the two private matrix directories recorded in `ramdir` and `bekkodir`, the clean temporary checkout at the pinned revision and this run's Scratch directory. That removes both GGUFs, encoder downloads, judgment files, 20 temporary Python packages, cache, build products, prompts, model output and logs. Preserve the existing interpreter, NDK, sources and earlier studies.
