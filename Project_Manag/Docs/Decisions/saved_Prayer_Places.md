# Saved prayer places

Selected by the owner on 2026-10-25 as part of completing unblocked features independently. Z7/Z6 adds saved places, a chosen active place and prayer-minute adjustments for each place, using the bundled city list and existing calculations. The calculation method, Asr/high-latitude choices, clock and notification choices remain shared, as explicitly chosen by the reader. A new place does not choose a religious authority silently.

## Storage and structure

Saved places belong in SQLite, as [Place and privacy](../Azan/Prayer_Times/location_And_Privacy.md) already specifies. `core/prayer/place/saved` owns the model, storage interface and SQL adapter; `viewmodel/prayer` owns migration and serialized changes. The place page gets a small saved-place control beside the existing prayer settings. New files stay grouped by responsibility; the current prayer calculations and shared design components keep their homes.

DataStore keeps the active place ID and the shared prayer choices. Loading resolves that ID through the place store; missing or inconsistent records are descriptive errors. The legacy single place and six adjustments migrate idempotently before the legacy keys are cleared. New places start with zero adjustments; switching back restores that place's values. Saved coordinates are not added to the personal-data export. Removing a place clears its identifying location fields; removing the active place clears the active selection before removing its record. Android scheduling continues to follow the effective active prayer settings.

## Responsive repair

The owner set **375 logical points (iPhone SE size) as the minimum acceptance width** on 2026-10-25. An earlier 320 dp stress capture was outside that target and is not an acceptance criterion. At 375 × 667 with 2× text and mirrored layout, coordinates and minute controls need room for the full value, and numeric values need their own reading direction. Three layout approaches were considered:

| Option | Tradeoff |
| --- | --- |
| A: stack all fields and labels | Full number visibility, with extra height even where the original pair already fits. |
| B: keep horizontal pairs and scroll values | Keeps density, but a reader cannot see an entire long coordinate at a glance. |
| C: adapt to the effective text width | Keeps the normal rows and stacks below 320 dp per text scale; preserves the original at normal phone widths. **Selected.** |

These were layout alternatives, not three rendered stylistic mockups. The selected repair uses the original controls and tokens. Coordinate captions and stepper values now resolve their own reading direction, while decimal entry is LTR. The normal composition remains unchanged. Rename/delete controls remain available even for a place whose time zone the current device cannot use.

An apparent clipped title in the 375-point capture came from capture timing. Waiting for pending UI work before comparing pixels, and inspecting text geometry, showed the original title fits without overflow. An attempted fitting-component change was removed; the shared header stays as it was.
