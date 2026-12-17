#!/bin/bash
set -eu
cd "$(dirname "$0")"
uv run art/dawn_formats.py
blender --background --factory-startup --python-exit-code 1 --python art/book.py
uv run art/web_scenes.py
