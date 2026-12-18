# Repeating direct retrieval experiments

[Direct study tools](../../../../Code/Development/Search_Investigation/Topic_Search/Direct/) compare specialist weights, neighbouring scores and query training without a topic catalogue. `Installations` owns the findings in `Project_Manag/Docs/Investigation/Search/Quran/direct_Retrieval.md`. This is a desktop study only. No training output goes into the app.

## Preparation

Follow [topic study setup](topic_Search.md) through the creation of the three temporary matrices. Its source rules, existing asset checks and cleanup apply. Keep the same `tools`, `py`, `work`, `assets` and `ram` variables. Resolve `installations` in [internal repo paths](../../Setup/internal_Repo_Paths.md). The measured CPU environment for `torchpy` is the existing `13_Answer_Lookup` research interpreter at `Cache/Research/LittleBit/Venv/bin/python` (Python 3.12, PyTorch 2.15.0+cpu, Transformers 5.19.0, safetensors 0.8.0). Use it read-only. No model repository code runs.

The three checkpoint folders belong to this fresh Scratch run. Use the revisions below and the SHA-256 pins in `english.py` and `tune.py`. The English comparison requires the actual specialist file. Its published example points to the base checkpoint.

```bash
direct="$tools/Direct"
prior="$installations/Project_Manag/Docs/Investigation/Search/Quran/Evidence/topic_Search_2026-12-13.json"
mkdir "$work/intfloat" "$work/mustapha" "$work/train"
base=https://huggingface.co/intfloat/e5-small/resolve/e272f3049e853b47cb5ca3952268c6662abda68f
special=https://huggingface.co/mustapha/e5-small-Quran/resolve/ad45e7fd7c358b6cde052adea37424df515b5cde
bekko=https://huggingface.co/hotchpotch/bekko-embedding-v1-a8m/resolve/c721113d59a1d91b447450324f51c4b3332c924a
for file in config.json tokenizer.json model.safetensors; do
  curl -fsSL "$base/$file" -o "$work/intfloat/$file"
done
for file in config.json tokenizer.json pytorch_model.bin; do
  curl -fsSL "$special/$file" -o "$work/mustapha/$file"
done
for file in config.json model.safetensors; do
  curl -fsSL "$bekko/$file" -o "$work/train/$file"
done
```

## Runs

Keep the numerical environment from the initial study. The CPU PyTorch runs use its NumPy and ONNX Runtime via `PYTHONPATH`. The two English BERT models use length-sorted batches of 24 and masked pooling. The runner checks the position buffer, then loads every parameter strictly. Only weights are loaded from the pinned PyTorch file.

```bash
export HF_HOME="$PWD/$work/hf" HF_HUB_OFFLINE=1 TOKENIZERS_PARALLELISM=false
export OMP_NUM_THREADS=2 MKL_NUM_THREADS=2
nice -n 10 uv run --no-project --python "$py" "$direct/context.py" "$work" "$ram" "$assets" "$prior" "$work/context.json"
export PYTHONPATH="$PWD/$work/env/lib/python3.12/site-packages"
nice -n 10 uv run --no-project --python "$torchpy" "$direct/english.py" "$work" "$assets" "$work/english.json"
nice -n 10 uv run --no-project --python "$torchpy" "$direct/tune.py" "$work" "$ram" "$assets" "$work/tune.json"
unset PYTHONPATH
uv run --no-project --python "$py" "$direct/evidence.py" "$work" "$prior" "$work/report.json"
```

Both supervised trials give equal weight to direct ranges and divide each range's weight among its references. The training objective compares against all 6,236 rows at temperature 0.04. A reference without a label can still be relevant.

- `context.py` fits an identity-initialized 384 by 384 projection for 20 full-batch updates, step 0.2 and a 0.01 penalty on deviation from identity. Neighbour scoring is a separate comparison.
- `tune.py` updates only the fourth query block (1,917,696 parameters) from a fresh model per language. Eight epochs, batch size 16, seed 20261213, AdamW at 0.00005 with weight decay 0.01 and gradient norm capped at 1. No test-based checkpoint selection. The minimum cosine between starting floating-point and ONNX query vectors must be at least 0.98.
- `evidence.py` checks the prior report's input digests, the common baseline scores and positive counts. Archive the resulting report with its checksum in Installations. Keep no trained weights or vectors. Complete the [topic study cleanup](topic_Search.md).
