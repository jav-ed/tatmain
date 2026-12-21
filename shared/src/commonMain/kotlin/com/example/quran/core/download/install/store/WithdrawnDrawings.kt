package com.example.quran.core.download.install.store

/**
 * The drawn places once downloaded from our server and taken out of the app: the town, the valley and the coast when the paintings came (owner, 2026-12-17), the
 * courtyard with the last hand-drawn pictures (2026-12-18). Their files and receipts are cleared from the phone at start ([DownloadStore.removeWithdrawnDrawings]) and
 * a queued request for one is dropped; their files stay on our server for the apps that still pin them.
 */
internal val WITHDRAWN_DRAWINGS = setOf("town", "valley", "coast", "courtyard")
