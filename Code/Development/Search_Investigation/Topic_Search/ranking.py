"""Common keyword, exhaustive dot-product and rank fusion baselines."""
import re
import sqlite3

import numpy as np

DEPTH = 100


def lexical(texts, questions):
    db = sqlite3.connect(":memory:")
    try:
        # Contentless FTS and in-memory temporary tables. The index never becomes display text.
        db.execute("PRAGMA temp_store=MEMORY")
        db.execute("CREATE VIRTUAL TABLE words USING fts5(body, content='', tokenize='unicode61 remove_diacritics 2')")
        db.executemany("INSERT INTO words(rowid,body) VALUES (?,?)", enumerate(texts, 1))
        ranks = []
        for text in questions:
            terms = re.findall(r"\w+", text)
            if not terms:
                raise ValueError("Empty keyword query")
            expression = " OR ".join(f'"{term}"' for term in terms)
            hits = db.execute("SELECT rowid FROM words WHERE words MATCH ? ORDER BY rank,rowid LIMIT ?",
                              (expression, DEPTH))
            ranks.append([row[0]-1 for row in hits])
        return ranks
    finally:
        db.close()


def fuse(first, second):
    # Equal weight reciprocal rank fusion. Resolve tied scores in reference order.
    result = []
    for left, right in zip(first, second, strict=True):
        scores = {}
        for ranking in (left, right):
            for rank, row in enumerate(ranking, 1):
                scores[row] = scores.get(row, 0.) + 1 / (60 + rank)
        result.append(sorted(scores, key=lambda row: (-scores[row], row))[:DEPTH])
    return result


def ranked(matrix):
    return np.argsort(-matrix, axis=1, kind="stable")[:, :DEPTH].tolist()
