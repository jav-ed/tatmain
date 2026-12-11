timing_review_code := justfile_directory() / 'Code/Development/Assets/Timing/Review'
timing_preview_code := justfile_directory() / 'Code/Development/Assets/Timing/Preview'
timing_speaker_code := justfile_directory() / 'Code/Development/Assets/Timing/Evaluation/Speaker'

# Download the two pinned speaker models once (about 53 MB, outside git, SHA-256 checked). Needs uv and network.
[group('timing')]
timing-speaker-fetch:
    uv run {{quote(timing_speaker_code / 'fetch.py')}}

# Compare the voice across the retained Al-Ma'idah recording with same- and other-reciter controls. Local CPU only, no Cloudflare; choose a new folder below Scratch/Audit.
[group('timing')]
timing-speaker out:
    uv run {{quote(timing_speaker_code / 'run.py')}} --out {{quote(out)}}

# Local review player for one surah, using retained originals and durable private decisions. Needs uv and FFmpeg.
# An empty cache is the Al-Ma'idah request; for any other surah pass its retained Whisper request folder.
[group('timing')]
timing-review port='18470' cache='':
    uv run {{quote(timing_review_code / 'server.py')}} --port {{quote(port)}} {{ if cache == '' { '' } else { '--cache ' + quote(cache) } }}

# Show real approval progress without exporting or calling Cloudflare.
[group('timing')]
timing-status cache='':
    uv run {{quote(timing_review_code / 'export.py')}} {{ if cache == '' { '' } else { '--cache ' + quote(cache) } }}

# Write an immutable numeric pack only when every ayah of the surah has an actual listening review that passes the export contract.
[group('timing')]
timing-export cache='':
    uv run {{quote(timing_review_code / 'export.py')}} --execute {{ if cache == '' { '' } else { '--cache ' + quote(cache) } }}

# Isolated workflow verification server; its decisions can never become a reviewed export.
[group('timing')]
timing-verify-server port='18471' cache='':
    uv run {{quote(timing_review_code / 'server.py')}} --validation --port {{quote(port)}} {{ if cache == '' { '' } else { '--cache ' + quote(cache) } }}

# Check a running loopback service; negative writes are attempted only against isolated validation state.
[group('timing')]
timing-verify url='http://127.0.0.1:18471':
    uv run {{quote(timing_review_code / 'Verification/service.py')}} --url {{quote(url)}}

# Verify the exact current public provider bytes, without mirroring audio; choose a new private receipt path.
[group('timing')]
timing-preview-provider out:
    uv run {{quote(timing_preview_code / 'provider.py')}} --out {{quote(out)}}

# Build immutable private review data. This does not create an approved app timing pack or call Cloudflare.
[group('timing')]
timing-preview-build receipt out:
    uv run {{quote(timing_preview_code / 'build.py')}} --provider-receipt {{quote(receipt)}} --out {{quote(out)}}

# Local browser verification with the same strict resource CSP as the protected HTTPS preview.
[group('timing')]
timing-preview-serve bundle port='18480':
    uv run {{quote(timing_preview_code / 'serve.py')}} --bundle {{quote(bundle)}} --port {{quote(port)}}

# Private static review transfer, separate from approved app objects; nothing is activated or reloaded.
[group('timing')]
timing-preview-stage bundle:
    uv run {{quote(timing_preview_code / 'Delivery/client.py')}} stage --bundle {{quote(bundle)}}

# Select only a verified preview and exact deployed Caddy route commit; dirty runtime work blocks activation.
[group('timing')]
timing-preview-activate bundle runtime_commit:
    uv run {{quote(timing_preview_code / 'Delivery/client.py')}} activate --bundle {{quote(bundle)}} --runtime-commit {{quote(runtime_commit)}}
