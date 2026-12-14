# Control libraries

*2026-12-14. Follow the [control decision](../../Decisions/ui_Helpers.md#choosing-an-interactive-control). Evaluate Compose Unstyled first for new interactive behavior. Tatmain owns the design and the API.*

## Where we use it

The [shared app](../../../../shared/build.gradle.kts) uses four modules from the [version catalogue](../../../../gradle/libs.versions.toml).

- [ValueRuler](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/controls/seek/bar/ValueRuler.kt) uses the slider for dragging, keyboard adjustment and accessibility progress. The reading settings own the size limits. A ruler reaches each whole size, while the ring buttons take two-unit steps up to the limits. Pinch zoom keeps its precision until a control changes it. While dragging, only the ruler and its preview need the new size. Apply it to the whole app when the gesture ends. [Measure the drag](../Performance/how_To_Measure.md#dragging-the-text-size-ruler) on an isolated install.
- [TabGroup](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/controls/selection/TabGroup.kt) adapts the [Unstyled tab group](https://composeunstyled.com/docs/components/tabgroup/) for both [reader navigation](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/settings/reading/ReadingAppearanceScreen.kt) and [segmented or illustrated choices](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/controls/selection/SegmentedTabs.kt). The library manages focus and selection. Tatmain draws the focus ring and mirrors horizontal arrow keys because 2.11.0 follows list order. Home and End still mean first and last. Stacked choices use Up and Down.
- [NameEditor](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/fields/NameEditor.kt) uses [UnstyledTextField](https://composeunstyled.com/docs/components/textfield/) with one Foundation text state for the draft, cursor, selection and keyboard composition. Search, passwords and note drafts keep their existing state contracts. [FieldSurface](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/fields/FieldSurface.kt) draws their focus and error outlines.
- [RemovalHost](../../../../shared/src/commonMain/kotlin/com/example/quran/core/design/components/rows/remove/RemovalDialog.kt) uses [DialogHost and UnstyledDialog](https://composeunstyled.com/docs/components/dialog/) for a collection or a note in the list. The host manages keyboard focus. Tatmain identifies the subject, places Keep first, hides the page from accessibility while the dialog is up and handles Android Back and Escape. A tap outside also keeps the item.

The [text size comparison](../../Setup/desktop_Setup.md#compare-text-sizes) shows the former controls beside the shared implementation. The [goal comparison](../../Setup/desktop_Setup.md#compare-controls) shares one illustrative goal between both sides. The button and switch modules remain isolated in its desktop source set. The production goal still measures the daily portion in ayat.

## Existing Foundation controls

Use the shared tab adapter when focus may activate a choice immediately. It adds keyboard navigation to the reader without another module. Giving every control the same behavior would let a focus change trigger an action. Keeping separate keyboard handlers for each tab style would duplicate the fixes for focus and direction.

For rows, the [radio group](https://composeunstyled.com/docs/components/radiogroup/) in 2.11.0 moves to the next or previous focus target. That can include a separate help button inside a row. Its toggle exposes checked state where our Compose checks expect selected state. Keep Foundation selection and group the rows. Revisit this if arrow navigation can skip auxiliary actions while Tab still reaches them.

| Family | What to preserve | When to reconsider |
| --- | --- | --- |
| `UnderlineTabs` for settings | Some choices have no selection. In the [sleep timer](../../../../shared/src/commonMain/kotlin/com/example/quran/feature/player/sheet/pages/PlayerOptions.kt), moving focus must never start a timer. | Try a shared tab implementation only if it supports the off state and separates focus from activation. |
| `SearchField`, `ValueField`, `WritingField` | A recent search replaces the query from outside the field. A second editable state would need to track the query, selection and composition across replacements. Value fields handle validation, decimals and password visibility. Notes own their draft and selection. | If editing or keyboard handling needs work, compare a single field with `NameEditor`. Preserve one source of truth, cursor position, input composition, clear and submit behavior. |
| Buttons, steppers and `SwitchRow` | Disabled limits, press feedback and a single switch target across the full row. | Revisit if the comparison solves a specific interaction problem or removes repeated behavior. |
| `ChoiceRow`, `ChoiceChip` and `PickRow` | Keep radio choices distinct from independent checkbox picks and from shortcuts that perform an action. | Compare group keyboard navigation if moving between options becomes difficult. |
| `SheetHost` and `SheetSurface` | Nested scrolling, keyboard clearance, dismissal and the player’s upward pull with an equivalent accessibility action. | Compare Drawer on a simple sheet first if a new gesture or focus requirement warrants it. |
| Playback and reader seeking | Fine seeking, the ruler lens, touch feedback and accessible progress adjustment. | Compare only if a replacement can preserve precision and match measured drag performance. |

## Compatibility and other candidates

[Compose Unstyled](https://klibs.io/project/composablehorizons/compose-unstyled) 2.11.0 lists Android, JVM and iOS and uses the MIT licence. Its [version catalogue](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/gradle/libs.versions.toml) uses Compose 1.12.0 and Android minimum 23. The modules resolve against the app's Compose 1.12.1. The MIT notice is in Sources and credits. Verify native interaction on iOS when a Mac is available.

| Candidate | What the library does | What remains ours |
| --- | --- | --- |
| [Drawer](https://composeunstyled.com/docs/components/drawer/) | Dragging and settling at defined heights. The older [Bottom Sheet](https://composeunstyled.com/docs/components/bottom-sheet/) is due for removal in 3.0. | `SheetHost` coordinates with scrollable content and opens a different page on an upward pull. That action also has a screen reader equivalent. Replacing it needs proof of both paths. Check [Android Back with the keyboard open](https://github.com/composablehorizons/compose-unstyled/issues/624) for modal drawers. |
| [Dropdown menu](https://composeunstyled.com/docs/components/dropdown-menu/) | Anchoring, keyboard navigation and focus between items | A good first candidate if we need a menu anchored to a control. Check long labels and narrow windows. [Issue 608](https://github.com/composablehorizons/compose-unstyled/issues/608) asks for sizing to the widest item. |

The [dropdown module](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/composeunstyled-dropdown-menu/build.gradle.kts) brings supporting modules for anchoring, escape handling and modals. Check the full dependency tree and release size before choosing it. Keep the public component in `core/design/components` and compare it with Foundation in the [catalogue](../../Setup/desktop_Setup.md#component-catalogue). Apply the [admission criteria](../../Decisions/ui_Helpers.md).

## Whole widget sets

[RikkaUI](../../Setup/repos_List.md) is a local reference. In `Repos/RikkaUi`, look under `components/src/commonMain/kotlin/zed/rainxch/rikkaui/components/ui/` for `tabs/Tabs.kt`, `button/Button.kt` and `slider/Slider.kt`. The tab list groups items for traversal, button variants share a touch target policy and the slider separates its thumb size from its track height. The useful idea is keeping those decisions in the component while a theme supplies the style. No RikkaUI code or dependency is included in Tatmain.

[Composables UI](https://composables.com/ui/docs/overview) adds styling over Compose Unstyled. Its individual source files are useful references. A second theme would duplicate the work of `QuranTheme` and `Parts`.

[Material 3 Multiplatform](https://klibs.io/package/org.jetbrains.compose.material3/material3) has a stable 1.13.0 release from 2026-12-01. The alpha note in the [versions snapshot](../../Research/versions_Snapshot.md) concerns the pairing with our pinned Compose version. The reason to keep our controls is the shared design across platforms and the cost of replacing existing behavior.
