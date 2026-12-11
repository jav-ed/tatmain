cloudflare_tools := justfile_directory() / 'Code/Development/Cloudflare'
cloudflare_ai_config := env('HOME') / '.config/fnox/cloudflare-ai.toml'
cloudflare_full_timing := justfile_directory() / 'Code/Development/Assets/Timing/Evaluation/Full/run.py'
cloudflare_legacy_maidah := '2a90c3ce22d81a77699bda8ed775949cf5a0689fd25e5477e950fb70d847020e'
cloudflare_chunks := justfile_directory() / 'Code/Development/Assets/Timing/Evaluation/Full/Chunks'

# Read today's account analytics through the jav Gmail AI Fnox config; no inference or billing change. Scope errors stay explicit.
[group('cloudflare')]
[positional-arguments]
cloudflare-usage *args:
    fnox exec -c {{quote(cloudflare_ai_config)}} -- uv run {{quote(cloudflare_tools / 'usage.py')}} "$@"

# Offline source/model/recovery validation for the exact Raad Al-Kurdi recording; out must be a new Scratch/Audit folder.
[group('cloudflare')]
cloudflare-maidah-plan out:
    uv run {{quote(cloudflare_full_timing)}} --recording Audio/MP3Quran/raad-kurdi-r1/005.mp3 --timings Audio/MP3Quran/raad-kurdi-r1-timings/005.json --surah 5 --out {{quote(out)}} --recover-missing-raw {{quote(cloudflare_legacy_maidah)}}

# Explicit one-time owner-authorized full inference. Consumes quota, retains raw bytes and refuses an existing recovery entry.
[group('cloudflare')]
cloudflare-maidah-recover out:
    fnox exec -c {{quote(cloudflare_ai_config)}} -- uv run {{quote(cloudflare_full_timing)}} --recording Audio/MP3Quran/raad-kurdi-r1/005.mp3 --timings Audio/MP3Quran/raad-kurdi-r1-timings/005.json --surah 5 --out {{quote(out)}} --recover-missing-raw {{quote(cloudflare_legacy_maidah)}} --execute

# Freeze private <=300 s windows of one surah (default set: Al-Kurdi); reads originals, writes analysis copies, performs no network requests.
[group('cloudflare')]
cloudflare-chunks-prepare out surah reciter='raad-kurdi-r1':
    uv run {{quote(cloudflare_chunks / 'prepare.py')}} --out {{quote(out)}} --surah {{quote(surah)}} --reciter {{quote(reciter)}}

# Offline verification of a frozen chunk plan; no inference or cache creation.
[group('cloudflare')]
cloudflare-chunks-plan plan:
    uv run {{quote(cloudflare_chunks / 'run.py')}} --plan {{quote(plan)}}

# Explicit bounded inference stage: maximum is 1 or 16; verified successes are reused, failed/partial calls stop.
[group('cloudflare')]
cloudflare-chunks-run plan maximum='1':
    fnox exec -c {{quote(cloudflare_ai_config)}} -- uv run {{quote(cloudflare_chunks / 'run.py')}} --plan {{quote(plan)}} --maximum-new-calls {{quote(maximum)}} --execute

# Offline merge requires every planned complete raw response and emits only unapproved ayah candidates.
[group('cloudflare')]
cloudflare-chunks-merge plan:
    uv run {{quote(cloudflare_chunks / 'merge.py')}} --plan {{quote(plan)}}
