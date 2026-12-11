# Moon and Nx around Gradle

Both tools can skip a Gradle invocation on a cache hit. That is useful only when the outer cache covers every relevant input and restores the required outputs. Neither removes the need to keep Gradle's task contracts correct.

## Moon 2.5.3

The already installed CLI is 2.5.3. The shallow reference clone is pinned to tag `v2.5.3` (commit `ec132a7`). Its [language support](https://moonrepo.dev/docs) puts Kotlin/Java at Tier 0: a system task, without inferred Gradle semantics. Its cache docs require explicit inputs and outputs; globs omit gitignored files. The experiment wraps a real scoped JVM test command and counts physical wrapper executions in a file excluded from the cache inputs. Replayed console output is not evidence of execution.

The experiment checked an unchanged repeat, deleted-report restoration, an unrelated Markdown file, a declared file, a declared environment value, an ignored undeclared file and failure propagation. Its input list is an experiment, not a complete production contract for external assets or JDK updates.

| Case | Seconds | Physical wrapper execution |
| --- | ---: | --- |
| First run, scoped native test restored by Gradle | 6.832 | Yes |
| Identical repeat | 0.165 | No, counter stays 1 |
| Delete both report directories | 0.165 | No, XML and HTML restored |
| Unrelated Markdown edit | 0.114 | No, same hash |
| Declared environment changes | 0.916 | Yes, hash changes |
| Declared file becomes bad | 0.265 | Yes, fails |
| Dependent task after that failure | 0.164 | Prerequisite executes/fails; dependent marker absent |
| Undeclared ignored file becomes bad | 0.165 | **False cached pass**, counter stays 5 |
| Force the command with that bad file | 0.266 | Executes and fails |
| Explicitly declare that ignored file | 0.265 | Executes and fails |
| Restore the declared file to good | 1.016 | Executes and passes |

Equal cache hashes and the independent execution counter confirm the hits; old console output was not used as proof. The cached repeat/restoration/unrelated edit all have hash `bc286afa8a067f1faca39c94f9294d550dde13f4616a6aec45e193e72a190e95`. A declared environment change gives `77bb2ae3f3ae3c61a8fb382833ff8f07969e2ef39de3284ca49082338635d2a8`. Recovery after a failed run executed again even when good input bytes returned (0.866 s, same original hash); the harness initially expected replay there and was corrected. That recovery observation is not a correctness failure.

**Verdict: shelve for this app.** Moon works as a generic wrapper and saves roughly a second on an already fast scoped native-cache hit. It does not reduce the 484 seconds of UI work when those inputs change. A second manually maintained cache contract for the Gradle graph, external assets and runtime is not justified by this measurement. Reconsider if the repository gains substantial non-Gradle work that needs a common orchestrator.

## Nx 23.3.0 and the Gradle plugin

Nx and `@nx/gradle` 23.3.0 are installed only inside Scratch; the matching shallow reference clone is pinned to tag `23.3.0`, commit `2b305ee`. The package selects Gradle plugin `dev.nx.gradle.project-graph` 0.1.25. [The official integration](https://nx.dev/docs/technologies/java/gradle/introduction) is stronger than Moon's generic system task: it reads Gradle's task graph, inputs, outputs and dependencies, and has optional test splitting.

Source inspection confirms explicit handling of Kotlin compile tasks, JVM Test tasks and KMP task-list mutation. It also shows graph generation invokes Gradle with `--no-configuration-cache`, and task input extraction mainly walks file inputs and dependent outputs. System properties and external runtime state still need an audit; inference must not be assumed complete. The first graph attempt was stopped for RAM conservation after 221.821 seconds, so that attempt proves neither compatibility nor incompatibility.

With the private daemon registry and lower limits, `nx show project :shared --json` completed in **51.542 seconds**. It found 492 targets in the shared module, including cacheable `jvmTest`, its reports and binary results, and compilation/resource dependencies. Its test target lists wrapper JAR/properties, `gradle.properties`, dependency outputs and external package versions. It does not list the original asset bytes or a runtime/environment fingerprint for the properties identified in the native inspection.

The default batched scoped command returned **exit 130**, with all 40 tasks skipped, despite printing a success heading. The supported `--testClassName=com.example.quran.core.time.JavaZonedClockTest` form reproduced it in 2.871 seconds. No complete test report was produced; these runs are not accepted as passing tests. A separate `--batch=false` experiment tested the ordinary executor path; this was a diagnostic comparison, not a silent production fallback.

| Ordinary executor experiment | Seconds | Result |
| --- | ---: | --- |
| First scoped invocation, 40 inferred tasks | 169.711 | Six JavaZonedClockTest tests pass; zero failures |
| Identical repeat | 2.921 | All 40 targets read from Nx cache |
| Delete the test XML/HTML directories | 2.875 | Reports restored from Nx cache |

An instrumented Scratch `gradlew` counted physical wrapper invocations. Its count stayed unchanged for both repeat and restoration; restored XML still contains just the six selected tests. Nx's first ordinary run reported 0/40 outer-cache hits, while its repeat reported 40/40. This is not a cold-machine benchmark: dependency and native build caches were warm, and the plugin adds modelling and orchestration work. The same daemon reached roughly 3 GiB RSS after those runs, despite a 1.5 GiB Java heap cap, illustrating why total RSS matters. No parallelism increase was accepted from Nx's generated recommendation.

**Verdict: shelve for this app.** Nx demonstrably understands this KMP graph and its ordinary executor can run, cache and restore the scoped task. It is not rejected as an unsupported language. But the tested default batch path was unreliable here, the ordinary path adds substantial first-run orchestration cost, and cache hits offer no improvement over the native baseline. We did not complete a full Nx source/environment/asset invalidation matrix or establish the cause of exit 130. Reconsider if cross-language orchestration or CI distribution becomes a requirement; do not infer that this local test proves iOS, Android device or remote-cache correctness.

## Decision boundary

Native Gradle already provides correct reuse/restoration once inputs are declared. Keep it as the owner of Kotlin test execution. No Moon/Nx configuration has been added to the real app. Graph inference is useful evidence of Nx's integration, but does not establish that a complete, trustworthy outer cache is ready to adopt.
