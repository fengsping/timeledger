# TimeLedger

[中文](README.md) · **English**

> 🎊 Happy New Year — let every day of 2027 be on the record.

Track daily work hours in a calendar and estimate salary by hourly rate and multipliers. Local-only Android app built with Kotlin and Jetpack Compose; the only network access is checking for updates.

**Entirely AI-generated code.** Humans only provide requirements, acceptance criteria, and feedback. No line here is hand-written legacy code.

## Features

- Month-view calendar that colors workdays / rest days / statutory holidays (built-in 2026–2027 holiday table)
- Multiple records per day: enter start and end times, or the duration directly; the two cross-check each other
- Salary = hourly rate × type multiplier (three customizable tiers: workday / rest day / holiday); wage calculation can be turned off entirely
- Statistics page: monthly working days, total and per-type hours, estimated pay, with a daily hours bar chart
- Export data to a JSON backup, or restore records (and pay settings) from a backup file
- Check for updates from the About page; a first-launch notice covers the app's purpose, open-source license, local-only storage, and data-loss disclaimer
- Dark / light theme follows the system
- Bilingual Chinese / English, manually switchable in settings or follow system

## Build

Requires JDK 17 and Android SDK 35.

```bash
gradle assembleRelease
```

If no `local.properties` is provided, set `ANDROID_HOME` or `ANDROID_SDK_ROOT` first.

## Dependencies

All from Maven; no vendored source:

- androidx: Compose, Material 3, Lifecycle, DataStore, Activity
- Kotlin stdlib, kotlinx.coroutines

## About AI generation

This project works as “humans set the exam, AI hands in the answer”: requirements, acceptance criteria, and UI feedback come from humans; code, resources, and build scripts are produced by AI. Some naming and comments may not look like typical human writing — that is expected.

There are already many open-source projects fully produced by AI on GitHub; this repo is just one ordinary sample.

## License

GPL-3.0, see [LICENSE](LICENSE).

You may freely use, modify, and distribute it; any modified version you distribute must also be open-sourced under GPL-3.0. It cannot be turned into a closed-source paid app.

## Notes

- Personal project, maintained as time allows
- Data lives in the app's private directory (DataStore); uninstalling the app clears it, no cloud sync
