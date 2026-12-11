test_runner := justfile_directory() / 'Code/Development/Testing/run.py'

# Non-UI JVM tests, including local asset/download checks; accepts --tests, --fresh, --timeout and --wait-lock.
[group('testing')]
[positional-arguments]
test-fast *args:
    uv run {{quote(test_runner)}} fast "$@"

# Headless Compose UI tests; uses the same compilation and a separate result cache.
[group('testing')]
[positional-arguments]
test-ui *args:
    uv run {{quote(test_runner)}} ui "$@"

# Full JVM regression suite, one worker; Android/iOS device proof remains separate.
[group('testing')]
[positional-arguments]
test-all *args:
    uv run {{quote(test_runner)}} all "$@"
