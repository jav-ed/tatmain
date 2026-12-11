# Decision: continuous reading in both directions

R12, 2026-10-25. The reader keeps the existing surah cards, ayah rows, fonts, actions and recitation controls. Its 375×667 Light baseline rated 8/10, so no visual redesign or alternative compositions were warranted. The change is reaching the previous surah without leaving the reader, while retaining the visible place. The checkpoint before source edits is `0649813`.

## Window and position contract

`ReaderSections` counts a contiguous window of loaded surahs. Each has one header item followed by its imported ayat. Forward loading stays near the final six items. Near the first six, the previous complete surah is inserted once scrolling has stopped; a finger or fling is not cancelled to insert data. Short surahs can leave an edge close enough to load another. Surah 1 and surah 114 bound the window.

The inserted item count is added to the first visible index, retaining its exact pixel offset through `LazyListState.requestScrollToItem`. The window and pending anchor change in one Compose snapshot. **Apply the request in a SideEffect after `ReaderList` composes the expanded LazyColumn provider:** the first visual experiment requested it directly from the loading coroutine and Compose clamped the request against the old item count, showing the end of the opened surah. A shared `ReaderWindowState` now owns both pieces until that SideEffect applies them; a pending anchor is included in saved state. Loading waits until the measured list count matches the current window, so it cannot extend from a mixed old-layout/new-data state. The bundled Compose Foundation 1.12.1 source confirms that a request takes effect on the next remeasure and cancels an in-progress scroll; this is why the prepend is idle-only.

The visible title and persisted place use the measured stable item key (`header:surah` or `surah:ayah`). An old measured index must not identify a new ayah during a prepend. Invalid keys fail descriptively. Before the first measurement, the validated initial/restored index supplies the opening position. The first-surah/count window is saved with Compose state alongside the list's own saved index; the app's persistent last-ayah setting still restores the reader after process closure.

Prepending does not itself retrigger recitation follow. A changed recited ayah and the existing forward player extension still do. The player extending beyond the window counts from its current first surah, not from the originally opened surah. All forward writes derive from the window owner's latest value, so an older playback snapshot cannot replace a newly prepended prefix. Imported text and translations, selection identities, notes and saved passages remain unchanged.

## File ownership

The existing `feature/reader/list/` grouping is retained. `ReaderScreen` no longer owns its forward-prefetch coroutine; its behavior is extended in the same extraction rather than copied.

```text
feature/reader/
  ReaderScreen.kt             # composes the reader and owns audio/actions
  list/
    ReaderSections.kt         # pure item/reference counting and stable-key validation
    ReaderWindow.kt           # one saved window/anchor owner, visible reference and edge loading
    ReaderList.kt             # existing rows/headers and post-composition anchor application
    FollowScroll.kt           # existing recitation travel, unchanged
    PinchToZoom.kt
    SurahHeader.kt
```

No source file move or package rename is needed; this is a responsibility extraction, not a Refac operation. Keep this grouping rather than introducing another reader state owner or duplicate prefetch code. All affected files stay under the coding limit of 300 code lines.
