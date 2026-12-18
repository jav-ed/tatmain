# Audio on a device

How recitations get onto a phone, an emulator or the desktop tool before the downloads exist, or when a check needs the files at once. The files are fetched first by `fetch_audio.py` (Quran_Resources, `Code/`) into the assets folder outside the repository (the local copy (Quran_Resources, `Project_Manag/Docs/Descr/inventory.md`)); `Code/Development/Device_Checks/install_audio.py` puts them where the app looks.

```bash
uv run Code/Development/Device_Checks/install_audio.py ar.alafasy-64kbps                       # the recitations into the app's folder on the ready device
uv run Code/Development/Device_Checks/install_audio.py ar.alafasy-64kbps --surahs 1,2,18       # a quick start with only these surahs
uv run Code/Development/Device_Checks/install_audio.py ar.alafasy-64kbps --desktop             # links the folder for the desktop tool, no device needed
uv run Code/Development/Device_Checks/install_audio.py raad-kurdi-r1 --surahs 1,36,67          # a recitation in one file per surah: pushes the mp3s and their ayah times (surah 23 and 100 play whole, they have no times)
```

## Fixture directories need write access too

`install_audio.py` gives the app write access to the **fixture directories**, as well as read access to their files: `a+rwx` on `Audio/` and on each explicitly installed reciter or timing directory, keeping the package's private parent and the original file modes. Without it an install by `adb push` leaves folders the app can read but not extend, and a later download fails when it creates its own target folder next to the pushed files (seen on the Android 14 `Tatmain_A8` AVD, where an older `Audio/` folder was `shell:ext_data_rw`, mode 2775). `run-as` cannot reach this external tree and shell `chown` is refused, so neither is the repair route. The helper grants no broad storage permission and changes nothing in production app storage. The hashes, captures and playback limits of the native catalogue are in [the native catalogue record](../../Assets/Reciters/catalogue_Verification.md).
