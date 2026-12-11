"""NumPy-only comparisons of unit-length speaker vectors. Every number here is a diagnostic, not an identification."""
import numpy as np

from decode import HOP, RATE, WINDOW


def centroid(vectors):
    mean = vectors.mean(axis=0)
    norm = np.linalg.norm(mean)
    if not norm > 0:
        raise ValueError('Vectors cancel out; no centroid exists')
    return mean / norm


def spread(values):
    values = np.asarray(values, dtype=np.float64)
    points = {'min': 0, 'p05': 5, 'p25': 25, 'median': 50, 'p75': 75, 'p95': 95, 'max': 100}
    result = {name: round(float(np.percentile(values, point)), 4) for name, point in points.items()}
    result.update(mean=round(float(values.mean()), 4), windows=int(values.size))
    return result


def auc(same, other):
    """Chance that a random same-voice score beats a random other-voice score: 0.5 means no separation, 1 perfect."""
    greater = (same[:, None] > other[None, :]).mean()
    ties = (same[:, None] == other[None, :]).mean()
    return round(float(greater + 0.5 * ties), 4)


def two_means(vectors, iterations=30):
    """Spherical 2-means with a deterministic start (the vector least like the centroid, then the one least like it).
    Returns labels and the cosine between the two cluster centres: near 1 means one voice cannot be split."""
    first = vectors[np.argmin(vectors @ centroid(vectors))]
    centers = np.stack([first, vectors[np.argmin(vectors @ first)]])
    for _ in range(iterations):
        labels = np.argmax(vectors @ centers.T, axis=1)
        if min(np.sum(labels == 0), np.sum(labels == 1)) == 0:
            raise ValueError('Two-means left a cluster empty')
        updated = np.stack([centroid(vectors[labels == k]) for k in (0, 1)])
        if np.allclose(updated, centers):
            break
        centers = updated
    labels = np.argmax(vectors @ centers.T, axis=1)
    return labels, float(centers[0] @ centers[1])


def runs(flags, starts, minimum):
    """Consecutive flagged windows (one hop apart) as (start_s, end_s, windows), at least `minimum` long."""
    groups, current = [], []
    for index, start in enumerate(starts):
        if flags[index] and current and start - starts[current[-1]] == HOP:
            current.append(index)
            continue
        if len(current) >= minimum:
            groups.append(current)
        current = [index] if flags[index] else []
    if len(current) >= minimum:
        groups.append(current)
    return [(starts[g[0]] / RATE, (starts[g[-1]] + WINDOW) / RATE, len(g)) for g in groups]


def ayah_matrix(starts, vectors, intervals):
    """Cosine between the mean voice of every pair of ayahs, from windows fully inside each interval.
    An ayah shorter than one window has no row (NaN), shown blank rather than guessed."""
    means = np.full((len(intervals), vectors.shape[1]), np.nan)
    for number, (begin, end) in enumerate(intervals):
        inside = (starts >= begin) & (starts + WINDOW <= end)
        if inside.any():
            means[number] = centroid(vectors[inside])
    return means @ means.T
