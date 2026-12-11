# Rules for the shrunk (release) build. The libraries bring their own consumer rules (kotlinx.serialization,
# DataStore, Compose), so this file only holds what this app needs on top. Add a rule here only after the shrunk
# build was seen to break (`assembleReleaseCheck`, install it, use the reader, the settings and the saved ayahs).
