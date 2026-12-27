# /// script
# requires-python = ">=3.11"
# ///
"""Move sentences out of the Kotlin code into the word files, with their translations, in one step.

    uv run Code/Development/Languages/move_words.py list <name> <path>...   number every sentence in these files (Scratch/Languages/<name>.list)
    uv run Code/Development/Languages/move_words.py apply <name>            read Scratch/Languages/<name>.sheet, write the word files, change the code

The English is taken from the code as it stands and is never typed again. A sheet has these lines (a sentence that is not named stays in the code):

    @prayer/times                                    the word file of the lines that follow
    12 removeVoice(voice) | German | Urdu            sentence 12 of the list, {1} is called {voice}
    13 =SharedPagesText.back                         sentence 13 is this expression, which exists already
    + key | English | German | Urdu                  a new sentence, for code that is changed by hand
    14 pause(voice) | German | -                     no Urdu yet: it is said in English and stands in the report of missing sentences
    + ayat | one: .. ; other: .. | one: .. | one: .. ; other: ..      a counted sentence

`const val` and plain vals of an object become getters, and the labels of an enum become lambdas, so they follow the language. What it cannot do safely it names at the end.
"""
from __future__ import annotations

import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
WORDS = ROOT / "shared/src/commonMain/words"
DESK = ROOT / "Scratch/Languages"
LANGUAGES = ("en", "de", "ur")
# A label of an animation is for us; a label of a row or a button is for the reader.
MOVES = re.compile(r'(animate\w+|AnimatedContent|Crossfade|transitionSpec).*label = "')
NOT_SHOWN = re.compile(r'\b(error|require|requireNotNull|check|checkNotNull|println|Json|Regex|stroke|fill|lucideIcon|SerialName|\w*PreferencesKey|Suppress|OptIn|Log\.\w)\s*[({]|label = "[a-z]|Exception\(|^\s*@')
ESCAPES = {"n": "\n", "t": "\t", '"': '"', "\\": "\\", "$": "$", "'": "'", "r": "\r", "b": "\b"}


@dataclass
class Literal:
    parts: list = field(default_factory=list)  # str, or list of nodes (an expression)
    start: int = 0
    raw: str = ""

    def sentence(self) -> str:
        n, out = 0, ""
        for part in self.parts:
            if isinstance(part, str): out += part
            else: n += 1; out += "{%d}" % n
        return out


def read_literal(text: str, i: int) -> tuple[Literal, int]:
    lit, buffer, begin = Literal(start=i), "", i
    i += 1
    while text[i] != '"':
        c = text[i]
        if c == "\\":
            if text[i + 1] == "u": buffer += chr(int(text[i + 2:i + 6], 16)); i += 6
            else: buffer += ESCAPES[text[i + 1]]; i += 2
        elif c == "$" and text[i + 1] == "{":
            nodes, i = read_code(text, i + 2, inner=True)
            if buffer: lit.parts.append(buffer); buffer = ""
            lit.parts.append(nodes); i += 1
        elif c == "$" and re.match(r"[A-Za-z_]", text[i + 1]):
            name = re.match(r"\w+", text[i + 1:]).group(0)
            if buffer: lit.parts.append(buffer); buffer = ""
            lit.parts.append([name]); i += 1 + len(name)
        elif c == "\n": raise SystemExit(f"move_words: a string is not closed near: {text[begin:begin + 80]!r}")
        else: buffer += c; i += 1
    if buffer: lit.parts.append(buffer)
    lit.raw = text[begin:i + 1]
    return lit, i + 1


def read_code(text: str, i: int, inner: bool = False) -> tuple[list, int]:
    nodes: list = []
    begin, depth = i, 0

    def flush(end: int) -> None:
        if end > begin: nodes.append(text[begin:end])
    while i < len(text):
        c = text[i]
        if text.startswith("//", i): i = text.find("\n", i) if "\n" in text[i:] else len(text)
        elif text.startswith("/*", i): i = text.index("*/", i) + 2
        elif text.startswith('"""', i):
            i = text.index('"""', i + 3) + 3
            while i < len(text) and text[i] == '"': i += 1
        elif c == "'": i = text.index("'", i + (3 if text[i + 1] == "\\" else 2)) + 1
        elif c == '"':
            flush(i); lit, i = read_literal(text, i); nodes.append(lit); begin = i
        elif inner and c == "{": depth += 1; i += 1
        elif inner and c == "}":
            if depth == 0: flush(i); return joined(nodes), i
            depth -= 1; i += 1
        else: i += 1
    flush(i)
    return joined(nodes), i


def joined(nodes: list) -> list:
    """Two strings with a plus between them are one sentence."""
    out: list = []
    for node in nodes:
        if isinstance(node, Literal) and len(out) >= 2 and isinstance(out[-2], Literal) and isinstance(out[-1], str) and out[-1].strip() == "+":
            left = out[-2]; between = out.pop()
            left.raw += between + node.raw
            parts = left.parts + node.parts; merged: list = []
            for p in parts:
                if isinstance(p, str) and merged and isinstance(merged[-1], str): merged[-1] += p
                else: merged.append(p)
            left.parts = merged
        else: out.append(node)
    return out


def source(nodes: list) -> str:
    return "".join(n if isinstance(n, str) else n.raw for n in nodes)


def literals(nodes: list):
    for node in nodes:
        if isinstance(node, Literal):
            yield node
            for part in node.parts:
                if not isinstance(part, str): yield from literals(part)


# "Horizon" -> …, == "Rainfall": a name the code compares with is saved on the phone or stands in a file. In another language it would not be found.
COMPARED = re.compile(r'^\s*(?:null, *)?(?:"[^"]*"(?:, *)?)+ *->|[=!]= *"')


def hidden(line: str) -> bool:
    """A line whose words no reader sees. A `checkNotNull(…)` inside a shown sentence does not make the sentence a message to us."""
    return bool(MOVES.search(line) or COMPARED.search(line) or NOT_SHOWN.search(re.sub(r"\$\{checkNotNull\([^)]*\)+\}", "", line)))


def is_text(sentence: str, line: str) -> bool:
    plain = re.sub(r"\{\d+\}", "", sentence)
    if not re.search(r"[A-Za-z]", plain) or hidden(line): return False
    if " " not in plain.strip() and re.search(r"https?:|[/_]\w|^\.?[\w-]*\.\w{2,4}$", plain): return False
    if re.search(r"[A-Za-z]{2}", plain) and (" " in plain.strip() or re.match(r"\W*[A-Z][a-z]", plain)): return True
    if plain != plain.strip() and re.search(r"[A-Za-z]{2}", plain): return True  # " and ", a piece between two others
    return "{1}" in sentence and " " in plain or bool(re.search(r'QuranText\(|append\(|-> "|else "', line)) and len(plain) > 1


def kotlin_files(paths: list[str]) -> list[Path]:
    found: list[Path] = []
    for p in paths:
        path = ROOT / p if (ROOT / p).exists() else ROOT / "shared/src/commonMain/kotlin/com/example/quran" / p
        if not path.exists(): raise SystemExit(f"move_words: no such path: {p}")
        found += sorted(path.rglob("*.kt")) if path.is_dir() else [path]
    return list(dict.fromkeys(found))


def listing(name: str, paths: list[str]) -> None:
    held = DESK / f"{name}.json"  # a second listing keeps the numbers of the first
    ids: dict[str, int] = {s: int(n) for n, s in json.loads(held.read_text(encoding="utf-8"))["sentences"].items()} if held.exists() else {}
    lines: list[str] = []
    seen: set[str] = set()
    for file in kotlin_files(paths):
        text = file.read_text(encoding="utf-8")
        rows = []
        for lit in literals(read_code(text, 0)[0]):
            line = text[text.rfind("\n", 0, lit.start) + 1: (text.find("\n", lit.start) + 1 or len(text) + 1) - 1]
            sentence = lit.sentence()
            if not is_text(sentence, line): continue
            again = sentence in seen
            seen.add(sentence)
            number = ids.setdefault(sentence, len(ids) + 1)
            given = [source(p) for p in lit.parts if not isinstance(p, str)]
            rows.append(f"{number}{'=' if again else ''} {'' if again and len(sentence) > 40 else json.dumps(sentence, ensure_ascii=False)[1:-1]}" + (f"  <{' ; '.join(given)}>" if given else ""))
        if rows: lines += [f"# {file.relative_to(ROOT) if 'commonMain' not in str(file) else str(file).split('quran/', 1)[1].split('com/example/quran/')[-1]}", *rows]
    DESK.mkdir(parents=True, exist_ok=True)
    (DESK / f"{name}.json").write_text(json.dumps({"paths": paths, "sentences": {str(n): s for s, n in ids.items()}}, ensure_ascii=False, indent=0), encoding="utf-8")
    (DESK / f"{name}.list").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(ids)} sentences in Scratch/Languages/{name}.list")


def object_name(word_file: str) -> str:
    return "".join(part[0].upper() + part[1:] for part in re.split(r"[/_]", word_file)) + "Text"


def forms(cell: str):
    if not re.match(r"(zero|one|few|many|other): ", cell): return cell
    return {m.split(": ", 1)[0].strip(): m.split(": ", 1)[1].strip() for m in re.split(r" ; ", cell)}


def write_words(new: dict[str, dict[str, dict]]) -> None:
    for word_file, languages in new.items():
        for language, sentences in languages.items():
            path = WORDS / language / f"{word_file}.json"
            entries = path.read_text(encoding="utf-8").rstrip().removesuffix("}").rstrip() if path.exists() else "{"
            known = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
            for key, value in sentences.items():
                if key in known:
                    if known[key] == value: continue
                    raise SystemExit(f"move_words: {language}/{word_file}.json already has '{key}' with other words")
                entries += ("," if entries != "{" else "") + f"\n  {json.dumps(key)}: {json.dumps(value, ensure_ascii=False)}"
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(entries + "\n}\n", encoding="utf-8")


def apply(name: str) -> None:
    desk = json.loads((DESK / f"{name}.json").read_text(encoding="utf-8"))
    sentences = desk["sentences"]
    calls: dict[str, tuple] = {}   # sentence -> (object, key, names) or (expression,)
    new: dict[str, dict[str, dict]] = {}
    word_file = None
    problems: list[str] = []
    for number, line in enumerate((DESK / f"{name}.sheet").read_text(encoding="utf-8").splitlines(), 1):
        line = line.strip()
        if not line or line.startswith("#"): continue
        if line.startswith("@"): word_file = line[1:].strip(); continue
        if m := re.match(r"(\d+) =(.+)$", line): calls[sentences[m[1]]] = (m[2].strip(),); continue
        cells = [c.strip().replace("\\n", "\n") for c in line.split(" | ")]
        if word_file is None: raise SystemExit("move_words: the sheet names no word file (@prayer/times) before its first sentence")
        if line.startswith("+ "):
            if len(cells) != 4: problems.append(f"line {number}: needs key | English | German | Urdu: {line[:90]}"); continue
            key, texts = cells[0][2:].strip(), [forms(c) for c in cells[1:]]
        else:
            m = re.match(r"(\d+) (\w+)(?:\(([\w, ]*)\))?$", cells[0])
            if not m or len(cells) != 3: problems.append(f"line {number}: needs 12 key(names) | German | Urdu: {line[:90]}"); continue
            if m[1] not in sentences: problems.append(f"line {number}: no sentence {m[1]}"); continue
            key, names = m[2], [n.strip() for n in (m[3] or "").split(",") if n.strip()]
            english = sentences[m[1]]; count = len(set(re.findall(r"\{\d+\}", english)))
            if len(names) != count: problems.append(f"line {number}: '{english}' has {count} gaps, {len(names)} named"); continue
            english = english.strip()
            for i, n in enumerate(names, 1): english = english.replace("{%d}" % i, "{%s}" % n)
            calls[sentences[m[1]]] = (object_name(word_file), key, names)
            texts = [english, cells[1], cells[2]]
        gaps = [set(re.findall(r"\{(\w+)\}", " ".join(t.values()) if isinstance(t, dict) else t)) for t in texts]
        for language, gap, text in zip(LANGUAGES[1:], gaps[1:], texts[1:]):
            if text == "-": continue
            if gap != gaps[0] and not isinstance(texts[0], dict): problems.append(f"line {number}: {language} has the gaps {sorted(gap)}, English has {sorted(gaps[0])}")
        for language, text in zip(LANGUAGES, texts):
            if text == "-": continue
            held = new.setdefault(word_file, {l: {} for l in LANGUAGES})[language]
            if key in held and held[key] != text: problems.append(f"line {number}: '{key}' is there twice with other words")
            held[key] = text
    if problems: raise SystemExit("move_words: nothing was changed.\n" + "\n".join(problems))
    write_words(new)
    changed, look = 0, []
    for file in kotlin_files(desk["paths"]):
        text = file.read_text(encoding="utf-8")
        used: set[str] = set()
        marks = rewrite(read_code(text, 0)[0], calls, text, used)
        if marks == text: continue
        done = settle(marks, file, look)
        for name_ in sorted(used): done = add_import(done, f"com.example.quran.core.language.words.{name_}")
        file.write_text(done, encoding="utf-8"); changed += 1
    print(f"{sum(len(v['en']) for v in new.values())} sentences in {len(new)} word files, {changed} Kotlin files changed")
    print("\n".join(["Look at these by hand:", *look]) if look else "nothing to look at by hand")


OPEN, CLOSE = "\ue000", "\ue001"  # mark a sentence that was moved, until its line is settled


def rewrite(nodes: list, calls: dict, text: str, used: set[str]) -> str:
    out = ""
    for node in nodes:
        if isinstance(node, str): out += node; continue
        call = calls.get(node.sentence())
        line = text[text.rfind("\n", 0, node.start) + 1: (text.find("\n", node.start) + 1 or len(text) + 1) - 1]
        if call and not hidden(line) or call and "label = " in line and "error(" not in line and "Exception(" not in line:
            given = [rewrite(p, calls, text, used).replace(OPEN, "").replace(CLOSE, "") for p in node.parts if not isinstance(p, str)]
            if len(call) == 1:
                expression = call[0]
                for i, g in enumerate(given, 1): expression = expression.replace(f"${i}", g)
                if m := re.match(r"(\w+Text)\.", expression): used.add(m[1])
            else:
                used.add(call[0])
                args = [g for i, g in enumerate(given) if call[2][i] not in call[2][:i]]
                expression = f"{call[0]}.{call[1]}" + (f"({', '.join(args)})" if args else "")
            whole = node.sentence()
            if len(call) > 1:  # a space at the edge joins two sentences and is no part of either
                if whole[0] == " ": expression = '" " + ' + expression
                if whole[-1] == " ": expression += ' + " "'
            out += OPEN + expression + CLOSE
        elif any(not isinstance(p, str) and any(True for _ in literals(p)) for p in node.parts):
            out += inside(node, calls, text, used)
        else: out += node.raw
    return out


def inside(node: Literal, calls: dict, text: str, used: set[str]) -> str:
    """A string that stays, with sentences inside its gaps that move."""
    raw = node.raw
    for part in node.parts:
        if isinstance(part, str): continue
        old = source(part); new = rewrite(part, calls, text, used).replace(OPEN, "").replace(CLOSE, "")
        if old != new: raw = raw.replace("${" + old + "}", "${" + new + "}")
    return raw


def settle(text: str, file: Path, look: list[str]) -> str:
    lines = text.split("\n")
    owner, enum, edge = "", None, 0
    enums: dict[str, set[int]] = {}
    for i, line in enumerate(lines):
        if re.match(r"\S", line) and not re.match(r"[})\]@/*]", line): owner = line
        if m := re.search(r"\benum class (\w+)\(.*\{\s*$", line): enum, edge = m[1], len(line) - len(line.lstrip())
        elif enum and re.match(r"\s*\}", line) and len(line) - len(line.lstrip()) <= edge: enum = None
        if OPEN not in line: continue
        indent = len(line) - len(line.lstrip())
        level = indent == 0 or indent == 4 and re.search(r"\b(object|class|interface)\b", owner)
        if m := re.match(r"(\s*)((?:private |internal |override )*)(const )?val (\w+)(: [^=()]+?)? = (?!remember|by )", line):
            # A session or a state made with a word in it must be made once: as a getter it would be a new one at every read.
            if level and re.match(r"(?!\w+Text\b)(mutable\w+|remember\w*|[A-Z]\w*)\(", line[m.end():]): look.append(f"{file}:{i + 1}: made once, so it keeps the language of that moment: {line.strip()[:110].replace(OPEN, '').replace(CLOSE, '')}")
            elif level: line = f"{m[1]}{m[2]}val {m[4]}{m[5] or (': String' if m[3] else '')} get() = {line[m.end():]}"
        elif enum and re.search(rf"(^\s*|[{{,] ?)[A-Z]\w*\([^()]*{OPEN}", line) and "->" not in line:
            for entry in re.finditer(rf"[A-Z]\w*\(((?:[^{OPEN}()]|\([^()]*\)|{OPEN}[^{CLOSE}]*{CLOSE})*)\)", line):
                cells = re.split(r", ", entry[1])
                enums.setdefault(enum, set()).update(n for n, c in enumerate(cells) if OPEN in c)
            line = re.sub(rf"{OPEN}([^{CLOSE}]*){CLOSE}", r"{ \1 }", line)
        elif indent <= 4 and level and not re.search(r"\bfun\b|get\(\)|->", line) or indent == 4 and re.match(r"\s*\"|\s*\ue000", line):
            look.append(f"{file.relative_to(ROOT)}:{i + 1}: may be read only once: {line.strip()[:110]}")
        lines[i] = line.replace(OPEN, "").replace(CLOSE, "")
    text = "\n".join(lines)
    for name, places in enums.items(): text = lazy_labels(text, name, places, file, look)
    return text


def lazy_labels(text: str, enum: str, places: set[int], file: Path, look: list[str]) -> str:
    m = re.search(rf"enum class {enum}\(([^()]*(?:\([^()]*\)[^()]*)*)\)[^{{]*\{{", text)
    if not m: look.append(f"{file.relative_to(ROOT)}: enum {enum} has no constructor on one line"); return text
    params = [p.strip() for p in re.split(r", (?=(?:private |internal )?va[lr] )", m[1].strip().removesuffix(","))]
    getters = []
    for n in sorted(places):
        if n >= len(params) or not (p := re.match(r"(?:private |internal )?val (\w+): String(\?)?( = .*)?$", params[n])):
            look.append(f"{file.relative_to(ROOT)}: enum {enum}, place {n} of its constructor is not a plain String"); continue
        kind = "(() -> String)?" if p[2] else "() -> String"
        params[n] = f"private val {p[1]}Words: {kind}{p[3] or ''}"
        getters.append(f"    val {p[1]}: String{p[2] or ''} get() = {p[1]}Words{'?.invoke()' if p[2] else '()'}")
    if 0 in places:  # an entry whose label stays in the code, a name, takes the same form
        text = text[:m.end()] + re.sub(r'(?m)^(\s*[A-Z]\w*\()("(?:[^"\\]|\\.)*")(?=[,)])', r"\1{ \2 }", text[m.end():].split("\n}", 1)[0]) + ("\n}" + text[m.end():].split("\n}", 1)[1] if "\n}" in text[m.end():] else "")
    head = text[:m.start(1)] + ", ".join(params) + text[m.end(1):m.end()]
    rest = text[m.end():]
    depth, end = 1, 0
    for end, c in enumerate(rest):
        depth += (c == "{") - (c == "}")
        if depth == 0: break
    body = rest[:end]
    if re.search(r";\s*(\n|$)", body): at = re.search(r";[ ]*(?=\n|$)", body).end(); body = body[:at] + "\n\n" + "\n".join(getters) + "\n" + body[at:].lstrip("\n").join(["\n", ""]) if body[at:].strip() else body[:at] + "\n\n" + "\n".join(getters) + "\n"
    else: body = body.rstrip().removesuffix(",") + ";\n\n" + "\n".join(getters) + "\n"
    return head + body + rest[end:]


def add_import(text: str, name: str) -> str:
    if f"import {name}\n" in text: return text
    imports = [m for m in re.finditer(r"^import ([\w.]+)(?: as \w+)?\n", text, re.M)]
    for m in imports:
        if m[1] > name: return text[:m.start()] + f"import {name}\n" + text[m.start():]
    if imports: return text[:imports[-1].end()] + f"import {name}\n" + text[imports[-1].end():]
    m = re.search(r"^package .*\n", text, re.M)
    return text[:m.end()] + f"\nimport {name}\n" + text[m.end():]


if __name__ == "__main__":
    if len(sys.argv) > 3 and sys.argv[1] == "list": listing(sys.argv[2], sys.argv[3:])
    elif len(sys.argv) == 3 and sys.argv[1] == "apply": apply(sys.argv[2])
    else: raise SystemExit(__doc__)
