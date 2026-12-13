# Control libraries

*2026-12-13. Keep Tatmain's shared components on Compose Foundation. Revisit one Compose Unstyled module when a concrete interaction is missing. This is a source review. No library was installed or measured.*

## What we would gain

[Compose Unstyled](https://klibs.io/project/composablehorizons/compose-unstyled) 2.11.0 lists Android, JVM and iOS and uses the MIT licence. Its [version catalogue](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/gradle/libs.versions.toml) uses Compose 1.12.0 and Android minimum 23. Our app uses 1.12.1 and minimum 24. This makes an experiment plausible. Only a build can establish compatibility.

| Candidate | What the library does | What remains ours |
| --- | --- | --- |
| [Tab group](https://composeunstyled.com/docs/components/tabgroup/) | Arrow keys, Home and End, activation on focus as an option | `UnderlineTabs` positions and animates the line, scrolls the active label into view, mirrors the layout and allows no selection. Most of the work stays. |
| [Drawer](https://composeunstyled.com/docs/components/drawer/) | Dragging and settling at defined heights. The older [Bottom Sheet](https://composeunstyled.com/docs/components/bottom-sheet/) is due for removal in 3.0. | `SheetHost` coordinates with scrollable content and opens a different page on an upward pull. That action also has a screen reader equivalent. Replacing it needs proof of both paths. Check [Android Back with the keyboard open](https://github.com/composablehorizons/compose-unstyled/issues/624) for modal drawers. |
| [Dropdown menu](https://composeunstyled.com/docs/components/dropdown-menu/) | Anchoring, keyboard navigation and focus between items | A good first candidate if we need a menu anchored to a control. Check long labels and narrow windows. [Issue 608](https://github.com/composablehorizons/compose-unstyled/issues/608) asks for sizing to the widest item. |

The [dropdown module](https://github.com/composablehorizons/compose-unstyled/blob/b1d7268ab2adc3f8992467994faf83ba76405329/composeunstyled-dropdown-menu/build.gradle.kts) brings supporting modules for anchoring, escape handling and modals. Check the full dependency tree and release size before choosing it. Keep the public component in `core/design/components` and compare it with Foundation in the [catalogue](../../Setup/desktop_Setup.md#component-catalogue). Apply the [admission criteria](../../Decisions/ui_Helpers.md).

## Whole widget sets

[Composables UI](https://composables.com/ui/docs/overview) adds styling over Compose Unstyled. Its individual source files are useful references. A second theme would duplicate the work of `QuranTheme` and `Parts`.

[Material 3 Multiplatform](https://klibs.io/package/org.jetbrains.compose.material3/material3) has a stable 1.13.0 release from 2026-12-01. The alpha note in the [versions snapshot](../../Research/versions_Snapshot.md) concerns the pairing with our pinned Compose version. The reason to keep our controls is the shared design across platforms and the cost of replacing existing behavior.
