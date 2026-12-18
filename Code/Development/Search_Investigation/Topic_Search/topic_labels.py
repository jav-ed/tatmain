"""Exploratory routing to topic IDs. Coverage is known by construction, no passages are scored."""
import numpy as np
from judgments import prompts
from matrices import encode
from ranking import lexical, ranked, fuse


def topic_scores(requests, labels, ranks):
    keys = list(labels)
    wanted = list(requests)
    report = {}
    for method, result in ranks.items():
        order = [[keys[row] for row in rows] for rows in result]
        report[method] = {
            "n": len(wanted),
            "top1": sum(key in hits[:1] for key, hits in zip(wanted, order, strict=True)),
            "top3": sum(key in hits[:3] for key, hits in zip(wanted, order, strict=True)),
            "top10": sum(key in hits[:10] for key, hits in zip(wanted, order, strict=True)),
            "top3_ids": {key: hits[:3] for key, hits in zip(wanted, order, strict=True)},
        }
    return report


def coverage_check(arabic, scores, labels, split):
    # A missing ID can still be related to a catalogue topic. This checks exact intent ID only.
    ids = list(arabic)
    outside = [i for i, key in enumerate(ids) if split[key] != "test" and key not in labels]
    best = scores.max(axis=1)
    cutoff = sorted(best[outside], reverse=True)[len(outside)//20]
    test = [i for i, key in enumerate(ids) if split[key]=="test"]
    covered = [i for i in test if ids[i] in labels]
    uncovered = [i for i in test if ids[i] not in labels]
    choices = [[list(labels)[j] for j in row[:3]] for row in ranked(scores)]
    return {"train_dev_outside": len(outside), "threshold_exclusive": float(cutoff),
            "test_covered": len(covered), "test_outside": len(uncovered),
            "raw_top3": sum(ids[i] in choices[i] for i in covered),
            "gated_top3": sum(ids[i] in choices[i] for i in covered if best[i]>cutoff),
            "outside_accepted": sum(1 for i in uncovered if best[i]>cutoff)}


def routing(model, arabic, spans, split):
    # Remove topics lacking direct reference judgments before forming the catalogue.
    labels = {k: v for k, v in prompts("topics.tsv","en").items() if k in spans}
    everyday = prompts("everyday.tsv","en")
    if len(labels) != 95 or len(everyday) != 30 or not everyday.keys() <= labels.keys():
        raise ValueError("Expected 95 labelled topics including all 30 English probe IDs")
    indexed = encode(model, labels.values())
    probes = encode(model, everyday.values())
    keyword = lexical(labels.values(), everyday.values())
    semantic = ranked(probes @ indexed.T)
    arabic_scores = encode(model, arabic.values()) @ indexed.T
    supported = {k: text for k, text in arabic.items() if k in labels}
    matching = ranked(arabic_scores[[key in labels for key in arabic]])
    coverage = coverage_check(arabic, arabic_scores, labels, split)
    # Leave each true topic out to see how convincing the closest wrong topic can be.
    distances = probes @ indexed.T
    chosen = np.argmax(distances, axis=1)
    first = np.max(distances, axis=1)
    for i, key in enumerate(everyday):
        distances[i, list(labels).index(key)] = -np.inf
    wrong = np.max(distances, axis=1)
    return {
        "open_arabic": coverage,
        "english": topic_scores(everyday, labels, {"keyword": keyword, "bekko": semantic,
                                                    "hybrid": fuse(keyword,semantic)}),
        "arabic": topic_scores(supported, labels, {"bekko": matching}),
        "english_leave_one_out": {
            "matched_top1_score_median": float(np.median(first)),
            "best_wrong_score_median": float(np.median(wrong)),
            "wrong_at_or_above_full_median": int((wrong>=np.median(first)).sum()),
            "top1_id": [list(labels)[j] for j in chosen],
        },
    }
