# Device check: headphone buttons

How to check what the headphone and earbud buttons do in Tatmain without headphones in hand, and what to know when reading the result. What the buttons do is written with their features: the recitation in [Background and devices](../../../Descr/Features/Audio_Player/background_And_Devices.md) (A10), the adhan in [Adhan voices and playback](../../../Azan/Adhan/adhan_Playback.md).

## Press the buttons

Start the sound in the app first (a recitation, an adhan preview, or a test call from Call to prayer, Test prayer notifications, with "Include adhan sound"), then:

```bash
uv run Code/Development/Device_Checks/Player/media_keys.py --device SERIAL headsethook headsethook double next previous stop
uv run Code/Development/Device_Checks/Player/media_keys.py --device SERIAL     # the state only, no press
```

Each step is sent with `cmd media_session dispatch`, the same route a wired or Bluetooth headset takes, and the script prints after each step which session Android gives the buttons to, every session of the app with its state, and every audio player of the app. `double` is two presses in one shell call, 20 ms apart. A test call plays for 8 seconds only, so send its steps with `--wait 1.5`. The script never starts sound and does not read the screens: capture them beside it (the player's clock tells whether sound really runs).

## What to know when reading it (2026-12-19, Galaxy S24+, Android 17)

- **Android gives a press to one session of the app that played last:** the one whose state matches whether that app's sound is active now. Sound at alarm volume is not counted, so during a call at prayer time a press went to the paused recitation, not to the adhan that was playing. That is why the recitation's session hands presses to the adhan.
- **`dumpsys audio` shows what the player reported, not what you hear.** The adhan's MediaPlayer, resumed by setting its speed, played on and stayed listed as paused, and Android then gave the buttons back to the recitation. Resuming with `start()` reports it. Compare with the clock on the screen when the two disagree.
- **A press that ends a sound and the press after it are 20 ms apart in a double press.** Anything that stops on a press must keep the next presses for a moment, or the second press lands on the next session.
- **Getting to the pages:** after opening the reader with `quran://read/36:1`, its back arrow sometimes needs two taps (the first clears the marked ayah). The `start_route` extra works only on a fresh start of the app.
