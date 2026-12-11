"""Compare the existing all-words substring contract with a real SQLite FTS5 index."""

import re
import sqlite3

from common import evaluate, fixtures

docs, _ = fixtures()
database = sqlite3.connect(":memory:")
database.execute("CREATE VIRTUAL TABLE corpus USING fts5(id UNINDEXED, language UNINDEXED, text, tokenize='unicode61 remove_diacritics 2')")
database.executemany("INSERT INTO corpus VALUES (:id, :language, :text)", docs)


def literal(query):
    words = query["text"].lower().split()
    return [{"id": d["id"], "text": d["text"]} for d in docs if
        d["language"] != query.get("exclude_language") and all(w in d["text"].lower() for w in words)][:3]


def fts(query):
    # Safe quoting lets arbitrary reader text enter MATCH without becoming query syntax.
    words = re.findall(r"\w+", query["text"], flags=re.UNICODE)
    match = " OR ".join('"' + w.replace('"', '""') + '"' for w in words)
    if not match:
        return []
    rows = database.execute("SELECT id, text FROM corpus WHERE corpus MATCH ? AND language != ? ORDER BY rank LIMIT 3",
        (match, query.get("exclude_language", "")))
    return [{"id": id_, "text": text} for id_, text in rows]


evaluate("literal", literal, {"contract": "all whitespace-separated case-insensitive substrings; all fixture documents"})
evaluate("sqlite_fts5", fts, {"sqlite": sqlite3.sqlite_version, "tokenizer": "unicode61 remove_diacritics 2", "terms": "OR", "ranking": "BM25"})
