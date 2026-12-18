# Repeating the topic search study

[Topic search tools](../../../../Code/Development/Search_Investigation/Topic_Search/) measure offline search in three read-only translations. `Installations` holds the report, reference judgments protocol, attributions and archived results in `Project_Manag/Docs/Investigation/Search/Quran/topic_Search.md`. This study uses no app build, phone or production service.

Follow the [text boundary](../../Decisions/quran_Text_Boundary.md) and [honoring the words of Ar-Rahman](../../Brand/honoring_The_Quran.md). Keep the original translations in their own repository. The model, the private memory-backed numerical matrices and the upstream research questions are temporary. Keep the two locally authored search lists separate from third-party study material. They are research inputs only. They are not reviewed app copy.

## Inputs

Use a fresh private directory under ignored Scratch and another directly under `/dev/shm`. Set `assets` from [internal repo paths](../../Setup/internal_Repo_Paths.md). The [encoder study](offline_Encoders.md) supplies the encoder and the strict reader. Only the default ONNX artifact and tokenizer of [Bekko a8m](https://huggingface.co/hotchpotch/bekko-embedding-v1-a8m) are needed. `judgments.py` downloads only the three question lists and six judgment files at a pinned revision. Review the terms and checksums before using them.

```bash
tools=Code/Development/Search_Investigation/Topic_Search
work=$(mktemp -d Scratch/Investigation/Search/topics-XXXXXXXX)
ram=$(mktemp -d /dev/shm/tatmain-topic-XXXXXXXX)
export UV_CACHE_DIR="$PWD/$work/cache" OPENBLAS_NUM_THREADS=1 PYTHONDONTWRITEBYTECODE=1
uv venv --python 3.12 "$work/env"
py="$work/env/bin/python"
uv pip install --python "$py" numpy==2.5.5 onnxruntime==1.32.0 tokenizers==0.23.3
url=https://huggingface.co/hotchpotch/bekko-embedding-v1-a8m/resolve/c721113d59a1d91b447450324f51c4b3332c924a
curl -fsSL "$url/onnx/model.onnx" -o "$work/bekko.onnx"
curl -fsSL "$url/tokenizer.json" -o "$work/tokenizer.json"
uv run --no-project --python "$py" "$tools/judgments.py" "$work"
```

## Local evaluation

The [direct retrieval follow-up](direct_Retrieval.md) reuses the temporary matrices. When running both studies, perform that comparison before cleanup.

Run the asset checker before and after the comparison. Investigate discrepancies without changing any source or manifest. The scripts reject a changed, writable, incomplete or misidentified input. The first step makes the temporary matrices. The second can be repeated until cleanup with a fresh output name.

```bash
nice -n 10 uv run --no-project --python "$py" "$tools/matrices.py" "$assets" "$work" "$ram"
nice -n 10 uv run --no-project --python "$py" "$tools/compare.py" "$work" "$assets" "$ram" "$work/results.json"
```

Verify the new report against the run inputs. Keep only the reviewed results in Installations. Never archive wording from a source or a model's vectors. After the archive checksum passes, remove the exact run directories in memory and Scratch, including the isolated environment and download cache. Keep earlier studies untouched.
