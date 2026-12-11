"""Where generated translation audio goes: a new folder below Local_Data/Speech/Translation_Audio/, never an existing one."""
from pathlib import Path

REPO = Path(__file__).resolve().parents[4]
OUT_ROOT = REPO / 'Local_Data' / 'Speech' / 'Translation_Audio'  # git-ignored on purpose, generated audio stays out of git


def new_run_folder(path):
    """Resolve --out and refuse a folder outside the root or one that exists, so nothing is overwritten."""
    folder = Path(path).resolve()
    if not folder.is_relative_to(OUT_ROOT):
        raise ValueError(f'--out must be below {OUT_ROOT}')
    if folder.exists():
        raise ValueError(f'{folder} exists already; choose a new folder, nothing is overwritten')
    return folder
