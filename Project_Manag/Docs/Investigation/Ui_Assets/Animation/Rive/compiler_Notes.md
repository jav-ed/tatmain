# What an independent RML compiler needs

**Feasibility study · 2026-12-14.** A narrow compiler is possible. Prefer [testing OpenRive](openRive.md) against the intended artwork before taking ownership of a second compiler. Our existing [binary writer](../../../../../../Code/Development/Design/Rive/writer.py) already emits basic shapes, nodes, linear keys and one looping state. Its names and state graph are specific to Dawn.

## What worked

We used [the Harbour source](../../../../../../Code/Development/Design/Rive/CLI/Markup/scene.rml), a second version with a different sun color, position and height, and a third with 50% opacity. A disposable extension to the writer parameterized animation names and shape opacity.

- **Direct XML.** Parse a restricted RML fragment. Resolve object IDs before translating keyed properties. Require the exact supported state graph. The prototype was about 100 lines including the inspection adapter and checks, in addition to the existing writer.
- **Official inspection output.** `rive inspect <folder> --json` returned a resolved hierarchy, defaults, enum names, references and keyframes. Converting that tree avoided some inference but coupled the build to CLI 1.14.1. The Luau-only project exposed no usable artboard tree.
- **Manual recreation.** A short Python function re-expressed the geometry and keys. All three methods generated the same bytes for each supported example. This is viable for a one-off. Every later visual edit needs repeating when both RML and Python are kept.
- **Existing importer.** OpenRive encoded the source differently. Its output and our compiler produced identical pixels in the same web player at 121 times per example, including the loop boundary. The official preview was sampled at nine times per example. The sun position, color and occlusion agreed, with small rasterization differences.

## Where the effort goes

The XML parser is the easy part. An implementation needs an explicit contract for every supported node and property.

| Boundary | Required checks |
|---|---|
| Input | Reject unknown attributes, unresolved IDs, unsupported scripts, invalid numeric values and incompatible versions. Include the source location. |
| Scene | Preserve front-to-back ordering, parent transforms, fill coordinates, origins and opacity. Distinguish an explicit zero from an omitted default. |
| Animation | Map source IDs to runtime indices in the correct reference space. Preserve frame rate, key order, easing, loop behavior, state names and transition targets. |
| Binary | Pin the [format version](https://rive.app/docs/runtimes/advanced-topic/format) and property definitions. Test decoding in the real players after every compiler or runtime update. |
| Validation | Compare changed properties, initial and final poses, intermediate frames and interactions. Loading a file successfully proves little about how it behaves. |

One failure illustrates the risk. An early adapter discarded opacity from inspection JSON and returned the exact same opaque binary as before. The direct parser rejected the unsupported field. After explicitly implementing opacity, the three output paths agreed. A production adapter must reject every unsupported change, including defaults a new CLI might add.

## Scaling beyond Harbour

Dawn contains 269 shapes, 2,096 polygon vertices and 6,549 numeric keyframes on 177 tracks. We generated its RML from the existing geometry and used OpenRive for the larger conversion. The small independent XML parser never handled that whole scene. The CLI listed 375 type names, covering much more than this study. Matching all of them is outside the [cost estimates](../animation_Options.md).
