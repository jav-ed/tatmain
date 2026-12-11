# Cloudflare

Cloudflare Workers AI is our working remote Whisper turbo service for development-time audio-to-ayah research, accessed directly through the jav Gmail account's private Fnox config. No Cloudflare MCP server or AI on the reader's phone is needed. Canonical Arabic remains unchanged, complete model responses stay private, and generated timings require explicit review before adoption. This folder owns the reusable operational facts; experiment results stay in the audio-timing investigation.

- [Account and credentials](account.md): exact Fnox config and variable names, account ownership, scoped token setup, secret handling and the distinction between inference and analytics permissions.
- [Free usage and pricing](usage.md): daily free allocation/reset, Turbo neuron estimates, the read-only `just cloudflare-usage` command, the current analytics permission limit and live schema/parsing gotchas. A list-price estimate does not establish a charge or exhaustion.
- [Whisper requests](whisper.md): selected model/settings, source and duration bounds, offline preparation/preflight, explicit inference, reusable pipeline ownership and short/window commands.
- [Response retention and recovery](retention.md): original input vault, complete raw recognized output, receipts/hashes, persistent cache layout, duplicate guards and the one explicitly authorized missing-transcript recovery.
- [Audio-timing investigations](../../Investigation/Audio_Timing/linker_Audio_Timing.md): actual pilot/cohort/full-surah results, remaining ambiguity and the decision evidence.
- [Reviewed ayah timing](../reviewed_Ayah_Timing.md): the runnable Al-Ma'idah review player, original-clock boundary auditioning, durable decisions, export contract and later hosting/native adoption.
