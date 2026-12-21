# refac on a Kotlin Multiplatform project: what works, what does not, and what to fix

Written 2026-10-10 for the people who maintain `refac`. It is a hand-over: what was run, what came out, what was checked, and what we think the causes and fixes are. Everything in the first four sections was run and measured on 2026-10-10 with `refac 0.1.4 (97c7a0c, built 2026-10-10 14:19 UTC)`. What could not be tested, and what is a guess, is marked as such.

## In short

`refac move` now works on this Kotlin Multiplatform project in one call: the six files moved, their package lines changed, and the imports in the twelve files that use them were rewritten. Two things were wrong afterwards, and the tool said "successfully refactored" both times:

1. **The moved files lost an import they needed.** `QuranText`, a function of the old package, was no longer found in four of the six moved files, so the module did not compile. The other same-package symbols the moved files used were imported correctly. The one that was missed is the only one that is an overloaded function (two functions with that name). This is the one real defect.
2. **The tool changed code it was not asked to change**: it re-wrapped a line inside one moved file and it removed an unused import from a file that only used a moved class. Both harmless at run time, both outside "move".

Everything else (package lines, imports in the users, the Markdown check, the speed) was fine or acceptable.

## The project, so the problem can be reproduced

- Kotlin 2.4.21, Compose Multiplatform 1.12.1, Android Gradle Plugin 9.3.3, Gradle 9.7.1. JDK 24 for the language server, JetBrains Android Studio runtime for Gradle.
- Gradle root with `settings.gradle.kts`, modules `:shared` (Kotlin Multiplatform library with the `jvm()` target, the Android KMP library plugin, `commonMain`, `commonTest`, `jvmMain`, `jvmTest`, `iosMain`, no `androidMain`), `:androidApp`, `:desktopApp`, and a `buildSrc`.
- The repository is private. The state before the move was the commit `f79dd2e` of `jav-ed/quran_App`; that history was restarted on 2026-10-30, so the commit exists only in [the backup](../../Setup/git_History.md). If the colleague has no access, the minimal reproducer below shows the same shape.
- The language server is the JetBrains Kotlin server 263.6379.0, started with `REFAC_KOTLIN_SERVER=/home/jav/Progs/kotlin-lsp/kotlin-server-263.6379.0` and `ANDROID_HOME=/home/jav/Progs/Android`. `refac doctor kotlin` says ready.

## What was run

One call, six moves of one folder (`shared/src/commonMain/kotlin/com/example/quran/core/design/components`, 16 files) into two new sub-packages: three input fields into `fields/` and three pickers into `pickers/`.

```bash
C=shared/src/commonMain/kotlin/com/example/quran/core/design/components
refac move --project-path "$PWD" \
 --source-path $C/SearchField.kt --source-path $C/WritingField.kt --source-path $C/CreateRow.kt \
 --source-path $C/ChipSection.kt --source-path $C/ReciterPicker.kt --source-path $C/TranslationPicker.kt \
 --target-path $C/fields/SearchField.kt --target-path $C/fields/WritingField.kt --target-path $C/fields/CreateRow.kt \
 --target-path $C/pickers/ChipSection.kt --target-path $C/pickers/ReciterPicker.kt --target-path $C/pickers/TranslationPicker.kt
```

The tool answered with six `old -> new` lines, this note, and a Markdown check, then exited `0`:

```
// Note: Kotlin Multiplatform: the Kotlin server cannot read this build, so it planned the change on a
// plain-JVM copy of every source set. Package lines and references to the project's own classes follow
// and imports of libraries it cannot see are kept. Compile every target afterwards.
// Note: Checked 153 Markdown files; updated 0 links in 0 files.
```

Time: 1 min 47 s wall clock, 523 s of CPU at about 500 percent (so the server and Gradle used several cores for the whole call).

## What came out, checked line by line

**Worked:**

- The six files are at their new paths (the tool deletes and creates, it does not run `git mv`; git sees the pairs as renames once they are committed).
- The `package` line of each moved file was changed (`...components.fields`, `...components.pickers`).
- Twelve files that use the moved classes got their imports changed (`import ...components.SearchField` became `import ...components.fields.SearchField`). A search for the old names afterwards found none left, in code and in the Markdown docs.
- The body of five of the six moved files is byte for byte what it was, apart from the package and import lines (compared with `git show HEAD:<old path>`).
- Two same-package neighbours that stayed behind were imported into the moved files by the tool: `PrimaryButton` (into `CreateRow`) and `ChoiceChip` (into `ReciterPicker` and `TranslationPicker`).

**Defect 1, a missing import (this is the one to fix).** After the call, `./gradlew :shared:compileKotlinJvm` failed with `Unresolved reference 'QuranText'` in four moved files (`SearchField.kt:67`, `WritingField.kt:60`, `ChipSection.kt:16`, `ReciterPicker.kt:25-27`). Before the move those files sat in the same package as `QuranText.kt`, so they needed no import. Afterwards they did. The tool did not add `import com.example.quran.core.design.components.QuranText`.

Evidence for the cause: for each moved file, we listed the symbols of the old package that it used and which of them the tool imported.

| Moved file | Same-package symbols it used | Imported by the tool |
|---|---|---|
| `SearchField` | `QuranText` | none |
| `WritingField` | `QuranText` | none |
| `CreateRow` | `PrimaryButton` | `PrimaryButton` |
| `ChipSection` | `QuranText` | none |
| `ReciterPicker` | `ChoiceChip`, `QuranText` | `ChoiceChip` only |
| `TranslationPicker` | `ChoiceChip` | `ChoiceChip` |

`QuranText` is the only symbol that is **overloaded**: `QuranText.kt` declares two top-level functions of that name, one taking a `String` and one taking an `AnnotatedString`. Every single-declaration symbol was imported, the one overloaded symbol was never imported. **Hypothesis (not confirmed in the tool's code):** when the tool resolves a reference to a declaration to decide which import to add, a call that matches several declarations is ambiguous and is skipped without a message.

**Defect 2, two changes outside the task.**

- `TranslationPicker.kt`: a call `ChoiceChip(language, selected?.language == language, { ... })` that stood on one line in the original was written on four lines in the moved file. The rest of the file was untouched. So the tool printed part of the file again (or ran a formatter on a range) in a file that was only meant to change package and imports.
- `SurahListScreen.kt`, a file that only uses a moved class: the line `import ...components.HairlineDivider` was removed. That import was unused in the original (the name occurs once in the file, in the import itself), so the compiler is happy, but a move must not tidy imports it was not asked to touch. It shows that the tool runs an "optimize imports" step on every file it edits.

**Where the tool was silent.** It reported success for all six paths, and the project did not compile. The note at the end says "Compile every target afterwards", so the tool knows it cannot promise this on a Kotlin Multiplatform project, but it printed `Alhamdulillah 6 requested paths were successfully refactored` first.

## Proposed fixes

1. **Import by name, and treat overloads as one symbol.** In Kotlin an import names a package and a simple name, and brings in every overload with it. So for a reference whose resolved candidates are several declarations in the same old package, one import of that name is right. If the resolution finds more than one target, take the set of fully qualified names, and if they all share one package and one simple name, add the import. This fixes `QuranText`.
2. **Do not rely on resolution alone for same-package references.** A cheaper rule that does not need the compiler: for every moved file, collect the simple names of the top-level declarations of the **old** package (all source sets of the module), and for each name that appears in the moved file as an identifier outside a comment or a string, and that is not declared in the moved file or in the new package, add the import. We did this by hand with a small script after the call and it produced exactly the missing `QuranText` import and nothing else (about 30 lines of Python, the full script is in the appendix; run on the moved files with the old package folder it re-added exactly `QuranText`, nothing else, and a second run changed nothing).
3. **Verify what was written before saying success.** After the edit, run one check on the files that were changed, on the plain-JVM copy the tool already has: compile the copy, or at least collect the identifiers that no longer resolve in the moved files. If anything does not resolve, either fix it with the rule above or end with a failure that lists the file, line and name, and put the files back (the tool already promises to restore everything on failure). A success message that is followed by "compile every target afterwards" is the weakest form of this.
4. **A move should only touch the package line and the import lines it has to change.** Do not format the file and do not optimize imports in files where only one import line has to change. Keep the original text of the file byte for byte for everything else. A simple acceptance check: remove `package` and `import` lines from the old and the new file and compare. Five of six matched here, the sixth is defect 2.
5. **Say what the copy was.** Print how many files were copied and what was left out. A repository with large reference clones, build folders or a `.git` folder should not be copied. The 1 min 47 s with 500 percent CPU suggests a lot of work. (We do not know what was copied.)

## What to test after the fix

Minimal reproducer (expected to show the defect; we did not run it in isolation, the real project shows it):

- A Kotlin Multiplatform module with `commonMain`. Package `demo.ui` with `Text.kt` declaring `fun Text(value: String)` and `fun Text(value: AnnotatedString)`, and with `Field.kt` calling `Text("x")`.
- `refac move --source-path .../demo/ui/Field.kt --target-path .../demo/ui/fields/Field.kt`.
- Expected: `package demo.ui.fields` and `import demo.ui.Text` in `Field.kt`, and the module compiles. Seen with the real project: no import.

More cases worth a test, none of them run on 2026-10-10:

- A moved file that uses a **class**, a **top-level property**, a **typealias**, an **extension function** (our `DrawScope.eightPointedStar`) and an **enum entry** of the old package.
- A moved file that uses `val x by remember { mutableStateOf(...) }` (Compose delegates need `getValue` and `setValue` imports). Our notes from 2026-10-09, on an older build, say the server then removed `getValue` and `setValue` imports and wrote fully qualified names where an import was wanted. We have **not** seen this again in the run above, and we did not look for it on purpose.
- A move of a file that is used from `commonTest`, `jvmTest`, `jvmMain` and `iosMain`. In this run the moved classes had no user in `iosMain` and none in a test source set, so the iOS part is unverified (we cannot compile iOS on this machine, it is Linux).
- A move between source sets (`commonMain` to `jvmMain`), and an `expect`/`actual` pair.
- A move of a file together with a file of the **same name** in another source set.
- A `rename` of a symbol that is used from `commonMain`, `androidApp` and `desktopApp`.
- Our earlier failure on the same project was `File ... not found`, undone, because the server did not model the Kotlin Multiplatform build. The plain-JVM copy now avoids it, which is the reason a direct move works at all. A test that the copy contains **every** source set that can reference the file (including `buildSrc`, which has its own Kotlin code, and `androidApp`, `desktopApp`) is useful.

## What we did around it

After the call: deleted the Kotlin incremental caches (`shared/build/kotlin`, `androidApp/build/kotlin`, `desktopApp/build/kotlin`), added the missing import with the script above, restored the original wrapping of the one line, and compiled `:androidApp` and `:desktopApp` and ran `:shared:jvmTest` (493 tests, 0 failures). Only then was the move committed. The checks are in `Scratch/Agent_Tasks/refac_kmp/verify.sh`, which is disposable.

## Where this is used

The file tree of the project is regrouped with this tool, see [File tree plan](../../../Live_Working/file_Tree_Plan.md). The setup of the language server on the development machine is in the javPc environment page of the `app-skills` skill.

## Appendix: the script that adds the missing imports

Usage: `python3 add_same_package_imports.py OLD_DIR MOVED_FILE [MOVED_FILE ...]`, with `OLD_DIR` the folder of the old package (the files that stayed).

```python
#!/usr/bin/env python3
"""After `refac move` of Kotlin files to a new package: adds the imports the moved files need for what stayed behind in the old package.

A file in package p sees every top-level declaration of p without an import. When it moves to p.sub it loses that, and refac
adds the imports it can resolve but skips overloaded functions (2026-10-10, see Project_Manag/Docs/Investigation/Tooling/refac_Kotlin_Multiplatform.md).
This looks at the simple names only, so overloads are no problem: every name that the moved file uses as an identifier, that is declared
at top level in a file left in the old package, and not declared in the moved file itself, gets `import <old package>.<name>`.

    add_same_package_imports.py OLD_DIR MOVED_FILE [MOVED_FILE ...]      OLD_DIR is the folder of the old package (the files that stayed)
"""
import re
import sys
from pathlib import Path

DECLARATION = re.compile(r"^(?P<mods>(?:(?:public|internal|private|data|enum|sealed|value|annotation|inline|suspend|operator|tailrec|const)\s+)*)(?:fun interface|fun|class|object|interface|val|var|typealias)\s+(?:<[^>]*>\s*)?(?:[\w<>?,. ]+\.)?(?P<name>\w+)", re.M)


def top_level_names(source: str) -> set[str]:
    return {m.group("name") for m in DECLARATION.finditer(source) if "private" not in m.group("mods").split()}


def code_only(source: str) -> str:
    source = re.sub(r"/\*.*?\*/", "", source, flags=re.S)
    return "\n".join(line for line in source.splitlines() if not line.strip().startswith("//") and not line.startswith(("import ", "package ")))


def main() -> None:
    old_dir, moved = Path(sys.argv[1]), [Path(p) for p in sys.argv[2:]]
    package = re.search(r"^package ([\w.]+)", next(old_dir.glob("*.kt")).read_text(), re.M).group(1)
    stayed = set().union(*(top_level_names(f.read_text()) for f in old_dir.glob("*.kt")))
    for file in moved:
        source = file.read_text()
        code = code_only(source)
        have = set(re.findall(r"^import ([\w.]+)", source, re.M))
        wanted = sorted(n for n in stayed - top_level_names(source) if re.search(rf"(?<![\w.]){re.escape(n)}\b", code) and f"{package}.{n}" not in have)
        if not wanted:
            continue
        lines = source.splitlines(keepends=True)
        last_import = max(i for i, line in enumerate(lines) if line.startswith("import "))
        lines[last_import + 1:last_import + 1] = [f"import {package}.{n}\n" for n in wanted]
        file.write_text("".join(lines))
        print(f"{file}: added {wanted}")


main()
```


## Update 2026-10-12: every Kotlin move failed without a reason

With the same `refac 0.1.4` (5b06440, built 2026-10-10 18:40 UTC), the same server and Android SDK variables and `refac doctor kotlin` saying ready, `refac move` of Kotlin files in this repository failed three times in a row, after 40 to 70 seconds each: a batch of 19 files of five folders (main and test), a batch of 6 files of three folders, and one single file with `--allow-single`. Every time the answer was only the first lines of the report, "Nothing was moved", "Kotlin: The move failed and every change was undone", and the list of the paths, with no reason. `--json` printed the same text as an `error` on stderr. Setting `JAVA_HOME` to the Android Studio runtime made no difference. Nothing was left changed. The tool's own safety page says a failed group is listed "with the reason", so the missing reason is the first thing to fix.

What changed in the repository since the move of 2026-10-10: new files under `entries/` (extension functions on `EntryProviderScope<NavKey>` of Navigation 3), a new `SunArc` with a `Canvas`, and a `feature/personal` folder that is the target (there is also a `core/personal` package). We did not find out which of them, if any, is the cause. The five folders were moved by hand (`git mv` and a rewrite of the package names) and the compiler and the tests checked the result.

## Update 2026-10-12, evening: the new build moves Kotlin again

With the build 81be858 of 2026-10-12 15:17 UTC (the version text still says `refac 0.1.4`), the same server and Android SDK variables, `refac move` worked on this repository. One batch of 30 files (the screens and helpers of `feature/prayer` and `feature/calendar` into new subfolders, main and test, nine of them in new packages that did not exist) took 1 min 46 s and one single file with `--allow-single` took 26 s. Both ended with exit code 0 and the list of paths.

What was checked, because "successfully refactored" is not the proof:

- Every one of the 31 moved files is identical to its original (`git show HEAD:<old path>`) apart from the `package` and `import` lines.
- The callers in other folders (`PrayerEntries`, `SpecialDaysScreen`, `PrayerFlowTest`, and the test of the month) got their imports, and the `// Note:` line named the 35 files whose content the move changes, which is what we needed to review them.
- No import was missing and no line was re-wrapped: the script of the first update (`add_same_package_imports.py`) found nothing to add.
- The compiler and the tests were the proof: `:androidApp:compileDebugKotlin`, `:desktopApp:compileKotlin` and all 941 jvm tests passed.

So the failures of the morning (three calls in a row with no reason) are gone with this build. We do not know whether the build fixed it or something in the repository did; the `// Note:` and the failure table of the new `kotlin.md` reference were not needed this time.

## Update 2026-10-21: 85 files in seven batches, and two things that stopped a batch

With `refac 0.1.4` (144e099, built 2026-10-16 17:58 UTC), the same server and SDK variables. Seven batches of 4 to 22 files moved 85 files (main and test, new folders, five source sets read through the plain-JVM copy), 25 to 90 s each, and every moved file was identical to its original apart from `package`, imports and fully qualified names that the tool shortens (`com.example.quran.core.time.ZonedClock` became `ZonedClock` with an import; `kotlin.math.abs` became `abs`). Two things stopped it, and a third was the known gap:

- **A symbolic link to a folder in the tree stops every call.** The repository has one tracked link, `.claude/skills` (it points at `.agents/skills`). Every `move`, dry run included, failed after about 85 s with `Kotlin — Cannot read <repo>/.claude/skills: Is a directory (os error 21)` and listed all paths as not planned. A copy of the link under another name failed the same way, so the scan reads any link as a file. Taking the link out of the tree while refac runs and putting it back worked (`Code/Tree/refac_batch.py` in the app-skills skill does it). Not following links, or skipping a link that points to a folder, would fix it.
- **A batch of two groups failed with `The server edited .../RamadanTest.kt, which refac cannot read: No such file or directory`.** The batch moved the prayer files and their tests into new folders and the calendar files into `count/`; `RamadanTest` is moved by the first group and calls into the second, so the plan of the second group edited it at the old path, which no longer existed after the first group had been applied to the copy. Run one after the other (one group per call), the same moves worked. A call that plans every group against the original tree, or that follows a moved file to its new path when it applies the edits of a later group, would fix it.
- **The import of an extension function was missed again** (`LazyListScope.typedResults` in `SurahListScreen`, a file that stayed while the function's file moved to a new package; the note listed other added imports but not this one). The compiler named it at once.

## Update 2026-12-21: moves work; three small slips inside a moved file

The server of 2026-11-01 still runs. One batch moved 10 files (7 main, 3 tests) of `core/download/install` into two new subfolders in about 80 s with 36 edits, and every module compiled after the steps below. Three things needed a hand afterwards, all found by `moved_identical.py` and `redundant_imports.py`:

1. **A private companion constant used in its own class got its full path.** In `SharedFiles.kt`, `folder / CLAIM` (with `private companion object { const val CLAIM = ... }` in the same class) became `folder / SharedFiles.Companion.CLAIM`. It compiles, but nothing needed to change: a member of the class's own companion needs no qualifier, before or after a move.
2. **A class that moved into the same package was written fully qualified, with a line break.** `private fun identity(file: PackFile) = FileIdentity(...)`, where `FileIdentity` is declared in the same moved file, became `= \n com.example.quran.core.download.install.store.FileIdentity(...)`. A reference to a declaration of the same file needs neither an import nor a qualifier.
2b. **A file that stayed behind got the same full paths.** `DownloadStore.kt` uses three of the moved classes; refac wrote them fully qualified at each use instead of importing them (it did import a fourth). `moved_identical.py` misses this because the file did not move: search the changed files for `com.example.quran.` outside import lines.
3. **Two moved tests got an import of their own new package** (`import ...install.center.DownloadStates` in `center/DownloadStatesTest.kt`). Harmless, and `redundant_imports.py --fix` removes it; the same as the gap of 2026-10-21.

**Proposed fix for 1 and 2:** after rewriting the references of a move, leave alone every reference whose target is declared in the same file (a class, its companion, a top-level declaration), and never reformat a line that was not otherwise changed.
