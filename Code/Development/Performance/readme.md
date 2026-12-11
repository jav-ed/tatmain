# Performance tools

Scripts that measure the speed of the app: `scrub_bench.py` times a finger on the seek bar of the player (the offscreen run, a step of the driver), `compose_reports.py` counts the composables that can skip a recomposition and names the classes that stop the others. The check on a phone (frames, memory, how the code was compiled) is `Code/Development/Device_Checks/Performance/phone_frames.py`.

[The performance review](../../../Project_Manag/Docs/Investigation/Performance/linker_Performance.md): what was measured, what it showed, what to do about it and how to measure again.
