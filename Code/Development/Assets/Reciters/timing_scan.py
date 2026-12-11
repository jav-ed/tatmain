"""The scans behind timing_diagnosis.py: where the boundaries of a published table meet a pause of the recording when the table is moved or stretched.

Only the loudness of the sound and the numbers of the table are read, never text. The pause itself is check_timings.has_dip, the test of the standard gate; nothing here decides whether a table may be used.
"""
import numpy as np

from check_timings import AFTER, BEFORE, CONTEXT, DIP, HOP, has_dip

# Rows of the loudness whose medians are computed at once (each row is 300 values), to keep the memory small.
CHUNK = 20_000
# A scan that moves the boundaries off the recording proves nothing: a shift or a map counts only when at least this share of the boundaries lies where a pause can be measured.
LEAST_MEASURED = 0.9


def dip_matrix(envelope, boundaries, shifts):
    """For every shift and boundary: 1 where the boundary moved by the shift has a pause, 0 where it has none, -1 where it is too close to an end of the recording to measure (check_timings.has_dip)."""
    matrix = np.full((len(shifts), len(boundaries)), -1, dtype=np.int8)
    for row, shift in enumerate(shifts):
        for column, boundary in enumerate(boundaries):
            found = has_dip(envelope, boundary + shift)
            if found is not None:
                matrix[row, column] = int(found)
    return matrix


def shares(matrix, columns):
    """Per shift: the share of the boundaries in [columns] that have a pause, nan where too few of them could be measured."""
    part = matrix[:, columns]
    measured = (part >= 0).sum(axis=1)
    hits = (part == 1).sum(axis=1)
    return np.where(measured >= LEAST_MEASURED * part.shape[1], hits / np.maximum(measured, 1), np.nan)


def best_place(found, shifts):
    """The shift with the highest share (the smallest move on a tie), the share there, and the median share at every shift more than 3 s away from it."""
    top = np.nanmax(found)
    candidates = np.flatnonzero(found >= top - 1e-9)
    best = candidates[np.argmin(np.abs(shifts[candidates]))]
    far = np.abs(shifts - shifts[best]) > 3
    return shifts[best], top, float(np.nanmedian(found[far]))


def dip_grid(envelope):
    """check_timings.has_dip for every 20 ms place of the recording at once: 1 where a pause is, 0 where none, -1 where the place is too near an end to measure.

    A boundary is rounded down to the grid of the loudness, so for a single boundary this may differ from has_dip by one step (see grid_agreement).
    """
    size = len(envelope)
    around, before, after = int(CONTEXT / HOP), int(BEFORE / HOP), int(AFTER / HOP)
    windows = np.lib.stride_tricks.sliding_window_view(envelope, 2 * around)
    centres = np.arange(around, size - around)
    medians = np.concatenate([np.median(windows[i:min(i + CHUNK, len(centres))], axis=1) for i in range(0, len(centres), CHUNK)])
    quietest = np.lib.stride_tricks.sliding_window_view(envelope, before + after + 1).min(axis=1)
    grid = np.full(size, -1, dtype=np.int8)
    grid[centres] = (quietest[centres - before] < DIP * medians).astype(np.int8)
    return grid


def grid_agreement(envelope, grid, samples=3000, seed=0):
    """The share of random places on which the grid says what check_timings.has_dip says; a low share means the grid must not be trusted."""
    places = np.random.default_rng(seed).uniform(0, len(envelope) * HOP, samples)
    same = 0
    for place in places:
        found = has_dip(envelope, place)
        same += (grid[int(place / HOP)] == -1) if found is None else (grid[int(place / HOP)] == int(found))
    return same / samples


def affine_share(grid, boundaries, scales, offsets):
    """The share of boundaries that meet a pause when the table is stretched by each scale and moved by each offset (place = scale * boundary + offset), as an array scales x offsets, nan where too few can be measured."""
    boundaries, offsets = np.asarray(boundaries), np.asarray(offsets)
    out = np.full((len(scales), len(offsets)), np.nan)
    for row, scale in enumerate(scales):
        index = ((scale * boundaries[None, :] + offsets[:, None]) / HOP).astype(np.int64)
        values = np.where((index >= 0) & (index < len(grid)), grid[np.clip(index, 0, len(grid) - 1)], -1)
        measured = (values >= 0).sum(axis=1)
        hits = (values == 1).sum(axis=1)
        out[row] = np.where(measured >= LEAST_MEASURED * len(boundaries), hits / np.maximum(measured, 1), np.nan)
    return out


def best_cells(found, scales, offsets, count, apart=(2e-3, 3.0)):
    """The [count] highest cells of an affine scan that are not neighbours of a higher one (a neighbour is closer than [apart] in scale and in offset), as (share, scale, offset)."""
    order = np.argsort(np.nan_to_num(found, nan=-1).ravel())[::-1]
    chosen = []
    for flat in order:
        row, column = divmod(int(flat), found.shape[1])
        if np.isnan(found[row, column]):
            break
        if all(abs(scales[row] - s) >= apart[0] or abs(offsets[column] - o) >= apart[1] for _, s, o in chosen):
            chosen.append((float(found[row, column]), float(scales[row]), float(offsets[column])))
        if len(chosen) == count:
            break
    return chosen
