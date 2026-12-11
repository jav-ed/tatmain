#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.12"
# ///
"""Download the two pinned speaker models once, check size and SHA-256, and keep them read-only outside git."""
import shutil
import urllib.request

from models import BASE, FOLDER, MODELS, model_path
from Archive.cache import digest, private_directory


def download(name, item):
    target = FOLDER / item['file']
    part = target.with_suffix('.part')
    with urllib.request.urlopen(BASE + item['file'], timeout=60) as response, part.open('xb') as file:
        shutil.copyfileobj(response, file)
    # The .part file is our own temporary copy, so removing a bad one deletes nothing of the owner's.
    if part.stat().st_size != item['bytes'] or digest(part) != item['sha256']:
        part.unlink()
        raise ValueError(f'Downloaded {name} differs from its pinned size or SHA-256; nothing was kept')
    part.chmod(0o444)
    part.rename(target)


def main():
    private_directory(FOLDER)
    for name, item in MODELS.items():
        if (FOLDER / item['file']).exists():
            print(f'{name}: already held, verifying')
        else:
            print(f'{name}: downloading {item["bytes"]:,} bytes')
            download(name, item)
        print(f'{name}: OK {model_path(name)}')


if __name__ == '__main__':
    main()
