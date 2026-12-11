# Decision: download connection and removal controls

**Implemented 2026-10-25 after checkpoint `3ee3ed3`.** SD4 adds an optional Wi-Fi-only policy and removal of extra downloads in the shared app and Android adapter. It keeps the existing acquisition, explicit consent, resumed-byte verification and shared-file ownership contracts. Production hosting is separate; the [font decision](font_Downloads.md) continues to require our own service and internal licensing.

## Structure and behavior

```text
shared/src/commonMain/.../core/download/
  policy/                # connection facts, saved policy and its live state
  install/               # existing queue plus coordinated removal
shared/src/commonMain/.../feature/downloads/
                         # existing hub and a small controls/confirmation component
androidApp/src/main/.../download/
                         # process-owned default-network observer and Wi-Fi-bound transport
```

No existing source needs moving. The policy stays outside general reading settings, beside the downloads that consume it; the existing DataStore remains its one persistence owner. The removal helper owns physical cleanup orchestration, while the existing center remains the authority for queue state and selected-resource protection.

- Wi-Fi-only defaults off for existing installations. When on, unknown, offline and other connections hold already-consented requests. Losing Wi-Fi cancels the running transfer and retains its bytes; returning Wi-Fi resumes queued requests while the app runs. A manual Pause stays paused. Restarted unfinished requests still require explicit Continue. A network callback is not a promise of OS background completion.
- The policy restricts network access, not local preparation: complete cached/staged inputs may still be verified and acquire their own receipt offline. The actual fetch boundary checks the latest platform route too, including its start/progress callbacks; missing input cannot silently turn local work into a disallowed connection. A policy hold remains queued, not a failed download. Metadata only establishes eligibility; every original byte still passes the existing hash checks.
- Android observes the **default** network, using capability callbacks instead of synchronous network queries inside callbacks. Wi-Fi is not assumed unmetered. [Android network-state guidance](https://developer.android.com/develop/connectivity/network-ops/reading-network-state) and [callback reference](https://developer.android.com/reference/android/net/ConnectivityManager.NetworkCallback) were checked on 2026-10-25. Only the normal network-state permission is needed, with no location/SSID inspection.
- Android Wi-Fi-only requests use a separate OkHttp pool, the chosen network's socket factory and DNS. This prevents an old mobile connection in the ordinary pool from being reused. Enabling the choice during an unrestricted transfer cancels/requeues it through that binding. A disconnected network does not silently switch the bound sockets to mobile. VPN routes are held with an explanation rather than bypassing the VPN or guessing its underlying network; turning the choice off explicitly uses the current connection. [Android Network API](https://developer.android.com/reference/android/net/Network#getSocketFactory()) and [Ktor engine configuration](https://ktor.io/docs/client-engines.html#okhttp) were checked on 2026-10-25. The existing engine/version is reused, not a new networking library.
- Bulk removal waits for the complete catalogue, names the scope before confirmation, stops/joins the current installer before deleting and respects shared-file ownership. Built-in files, personal data and selected fonts stay. New Get requests wait until cleanup ends. It must not delete data under an active transfer or silently remove selected fonts.
- Pending removal IDs are published immediately. Font settings reopen acquisition if a stale row is tapped during cleanup, and the selection contract rejects a face being removed. A newly selected face cannot become the bulk worker's next deletion. The removal plan uses existing pack state instead of checking every unrequested staging directory on each progress redraw.
- A fresh Get made during cleanup keeps its queue state; an older install's late publication cannot replace it. After deletion, queued requests re-evaluate the connection and new manual pauses re-evaluate retained bytes. A cached file removed by the old request cannot leave the new one labelled as ready or waiting for an unrelated pack.
- Reading choices and font families observe on-disk availability revisions as well as queue phases. Bulk cleanup can change a phase before physically removing a receipt; the later disk event must still evict the removed translation/font. Actual per-kind available IDs suppress unrelated audio progress and prevent an unchanged early snapshot from hiding the final removal.
- A platform that cannot report its connection does not claim Wi-Fi enforcement. Native Android switching and lifecycle evidence and the first iOS implementation/build remain separate platform checks.
