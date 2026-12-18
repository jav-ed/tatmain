#!/usr/bin/env python3
"""Compile and link the Android atmosphere programs with the app's GLES 3 preludes."""

import re
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

from import_into_app import REPO

GL = REPO / "shared/src/androidMain/kotlin/com/example/quran/core/design/gl"


def source(file: str, constant: str) -> str:
    path = GL / file
    matches = re.findall(rf'const val {constant} = """(.*?)"""', path.read_text(), re.DOTALL)
    if len(matches) != 1:
        raise SystemExit(f"Expected one shader constant {constant} in {path}, found {len(matches)}")
    return matches[0]


def check(name: str, file: str, vertex: str = "VERTEX", fragment: str = "FRAGMENT", define: str = "", *, fragment_file: str | None = None) -> None:
    with TemporaryDirectory() as folder:
        paths = []
        for stage, extension, constant in [("VERTEX", "vert", vertex), ("FRAGMENT", "frag", fragment)]:
            prelude = source("GlProgram.kt", stage + "_PRELUDE")
            path = Path(folder) / f"{name}.{extension}"
            shader_file = fragment_file if stage == "FRAGMENT" and fragment_file else file
            path.write_text(prelude + define + "\n" + source(shader_file, constant))
            paths.append(path)
        subprocess.run(["glslangValidator", "-l", *paths], check=True)


if __name__ == "__main__":
    check("rain", "RainPass.kt", "RAIN_VERTEX", "RAIN_FRAGMENT")
    check("snow", "ParticlePass.kt")
    check("fireflies", "ParticlePass.kt", define="#define FIREFLIES")
    check("leaves", "FallingLeaf.kt", "FALLING_VERTEX", "LEAF_FRAGMENT")
    check("petals", "FallingLeaf.kt", "FALLING_VERTEX", "PETAL_FRAGMENT", "#define PETALS", fragment_file="FallingPetal.kt")
