# Making a Rive file

**2026-12-14.** The Editor is optional. Rive's CLI can author scenes in text and publish a file without opening the Editor. Our Python generator already produces the small subset needed for Dawn. The [independent Dawn file](playback.md) and [CLI-published Harbour file](official_CLI.md#signed-harbour-test) produced different results on the web.

## Vocabulary

- **RML** is XML describing the artboard, drawing order, shapes, keys and state graph. A simple project can use only RML.
- **Luau** runs code to draw or react to input. A project can be entirely script-driven. A script needs signing for the supported distribution path.
- **`.riv`** is the runtime binary. **`.rev`** is the editable Editor project. Kotlin loads the runtime file.
- **The Rive CLI** validates and renders source, inspects the scene, tests scripts and publishes through Rive. **OpenRive** is an independent project with an RML importer and binary writer.

## Which workflow fits?

| Goal | Route | Limit |
|---|---|---|
| Create and preview art without Python or the Editor | [Local CLI with RML or Luau](official_CLI.md) | CLI 1.14.1 kept the preview in memory. |
| Produce a `.riv` through the official CLI | [Authenticated publishing](official_CLI.md#what-publishing-changes) | The workspace plan applied even to our script-only test. The web player showed the splash. |
| Compile original RML without hosting or an account | [OpenRive](openRive.md) | Tested on script-free examples. Validate the original source and compare frames. |
| Generate original artwork procedurally | Our Python generator below | Supports only the features we implement. |
| Deliver a custom drawing with no external player | [Compose Canvas](../compose_And_Icons.md) | The app owns the choreography and interaction. |

The [CLI](https://rive.app/docs/cli/overview) offers live previews, verification, tests, screenshots and benchmarks. It can help prototype an idea. For a single RML source, compile it directly. The [small parser experiment](compiler_Notes.md) covered Harbour only. Keeping two manually synchronized implementations is expensive.

## What our writer does

[The scene](../../../../../../Code/Development/Design/Rive/dawn.py) supplies geometry, gradients and keyframes to [writer.py](../../../../../../Code/Development/Design/Rive/writer.py). It serializes a [Rive 7.6 object stream](https://rive.app/docs/runtimes/advanced-topic/format) with one artboard, one looping timeline and a state machine. The [runtime declarations](https://github.com/rive-app/rive-runtime/tree/fd487ddfc9a9c4d4a520fee43719a8cc40d6239b/include/rive/generated) identify the property and object numbers. Draw overlapping siblings front to back. Painting the sky first in the stream obscures the landscape.

This replaces the final encoding step for our small scene. We have no RML parser, general compiler, Editor round trip or signing service. Supporting a new shape means extending the writer and checking both players. Full support for [bones](https://rive.app/docs/editor/manipulating-shapes/bones), [constraints](https://rive.app/docs/editor/constraints/constraints-overview) and [data binding](https://rive.app/docs/editor/data-binding/overview) would be a larger commitment. [Embedded scripts](https://rive.app/agents) have a signing requirement. Dawn contains none.

## What causes the splash?

For RML and our tested script-only project, the [publishing path and plan](official_CLI.md#what-publishing-changes) determine whether an official export carries the watermark. The runtime can display it as part of file playback. The [runtime tests](https://github.com/rive-app/rive-runtime/blob/main/tests/unit_tests/runtime/watermark_playback_test.cpp) include playback without one. A branding-free local preview does not predict the contents of a subsequent Free export.

The MIT grants for the [Android](https://github.com/rive-app/rive-android/blob/11.17.2/LICENSE), [web](https://github.com/rive-app/rive-wasm/blob/2.59.0/LICENSE) and [C++](https://github.com/rive-app/rive-runtime/blob/main/LICENSE) runtimes require retaining their copyright and permission notices when distributing them. We found no equivalent grant covering the official Editor or CLI. Check [service terms](https://rive.app/docs/legal/terms-of-service) separately. Successful playback alone cannot settle commercial rights for a preview file.
