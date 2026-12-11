import 'Code/Just/timing.just'
import 'Code/Just/cloudflare.just'

import 'Code/Just/testing.just'
import 'Code/Just/release.just'

default:
    @just --list

[doc('Delete all Scratch contents and recreate empty Agent_Tasks, Audit, Design, and Screenshots folders.')]
scratch-clean:
    bash Code/Development/Scratch/clean.sh
