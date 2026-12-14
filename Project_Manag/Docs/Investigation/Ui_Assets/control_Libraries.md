# Control libraries

*2026-12-14. Tatmain's shared components use Compose Foundation. The [desktop comparison](../../Setup/desktop_Setup.md#compare-controls) runs Compose Unstyled alongside the current controls. Consider adoption one interaction at a time.*

## What the comparison shows

Both sides use the same sample data, Ink palettes, typography and original landscape. The left side uses the app's `UnderlineTabs`, `SeekBar`, `SwitchRow` and `PrimaryButton`. The right side uses [four unstyled primitives](../../../../desktopApp/src/comparison/kotlin/com/example/quran/comparison/TrialControls.kt). With matched styling the two look very similar at rest. The graduation marks, gold thumb, outlined selection, switch tick and filled action in Custom are our design choices. Any of them could be applied to the existing components.

The main reason to consider Unstyled is interaction. The desktop prototype exercises arrow-key selection and minute adjustments, and the library handles focus and selection for a tab group. A general slider still leaves us with the reader's own ruler, fine seeking and touch feedback. Keep the existing controls until a specific need pays for a new dependency. Follow the [design priorities](../../../../DESIGN.md#intent) when comparing alternatives.

The experiment uses a separate `comparison` source set. It establishes JVM compatibility. Mobile accessibility, platform gestures, size and performance need their own evidence before adoption.

## A hybrid control

The [text size example](../../Setup/desktop_Setup.md#compare-text-sizes) pairs the existing `RingButton` with an Unstyled slider. The buttons retain the app's two-unit steps, including the shorter last step at a limit. The ruler can reach each whole size directly. This matters when an intermediate size lies between two button steps. The app supplies the allowed ranges and shows the result through its own preview. The experiment keeps the reader's saved choices untouched.

## What we would gain

[Compose Unstyled](https://klibs.io/project/composablehorizons/compose-unstyled) 2.11.0 lists Android, JVM and iOS and uses the MIT licence. Its [version catalogue](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/gradle/libs.versions.toml) uses Compose 1.12.0 and Android minimum 23. The prototype resolves the modules against the app's Compose 1.12.1.

| Candidate | What the library does | What remains ours |
| --- | --- | --- |
| [Tab group](https://composeunstyled.com/docs/components/tabgroup/) | Arrow keys, Home and End, activation on focus as an option | `UnderlineTabs` positions and animates the line, scrolls the active label into view, mirrors the layout and allows no selection. Most of the work stays. |
| [Drawer](https://composeunstyled.com/docs/components/drawer/) | Dragging and settling at defined heights. The older [Bottom Sheet](https://composeunstyled.com/docs/components/bottom-sheet/) is due for removal in 3.0. | `SheetHost` coordinates with scrollable content and opens a different page on an upward pull. That action also has a screen reader equivalent. Replacing it needs proof of both paths. Check [Android Back with the keyboard open](https://github.com/composablehorizons/compose-unstyled/issues/624) for modal drawers. |
| [Dropdown menu](https://composeunstyled.com/docs/components/dropdown-menu/) | Anchoring, keyboard navigation and focus between items | A good first candidate if we need a menu anchored to a control. Check long labels and narrow windows. [Issue 608](https://github.com/composablehorizons/compose-unstyled/issues/608) asks for sizing to the widest item. |

The [dropdown module](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/composeunstyled-dropdown-menu/build.gradle.kts) brings supporting modules for anchoring, escape handling and modals. Check the full dependency tree and release size before choosing it. Keep the public component in `core/design/components` and compare it with Foundation in the [catalogue](../../Setup/desktop_Setup.md#component-catalogue). Apply the [admission criteria](../../Decisions/ui_Helpers.md).

## Whole widget sets

[RikkaUI](../../Setup/repos_List.md) is a local reference. In `Repos/RikkaUi`, look under `components/src/commonMain/kotlin/zed/rainxch/rikkaui/components/ui/` for `tabs/Tabs.kt`, `button/Button.kt` and `slider/Slider.kt`. The tab list groups items for traversal, button variants share a touch target policy and the slider separates its thumb size from its track height. The useful idea is keeping those decisions in the component while a theme supplies the style. No RikkaUI code or dependency is included in Tatmain.

[Composables UI](https://composables.com/ui/docs/overview) adds styling over Compose Unstyled. Its individual source files are useful references. A second theme would duplicate the work of `QuranTheme` and `Parts`.

[Material 3 Multiplatform](https://klibs.io/package/org.jetbrains.compose.material3/material3) has a stable 1.13.0 release from 2026-12-01. The alpha note in the [versions snapshot](../../Research/versions_Snapshot.md) concerns the pairing with our pinned Compose version. The reason to keep our controls is the shared design across platforms and the cost of replacing existing behavior.
