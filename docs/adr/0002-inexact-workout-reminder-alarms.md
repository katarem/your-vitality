# ADR 0002: Inexact alarms for workout reminders

- Status: accepted
- Date: 2026-12-14

## Context

Workout reminders notify the user at a chosen time on the active plan's training days. ADR 0001 listed exact
alarms among the Android-specific features we expected to need. Android offers three ways to run work at a time of
day:

- **Exact alarms** (`setExactAndAllowWhileIdle`) need `SCHEDULE_EXACT_ALARM`, which is denied by default for new
  installs from Android 14 and must be granted by the user in a special-access settings screen, or
  `USE_EXACT_ALARM`, which Google Play reserves for alarm clock and calendar apps. They also cost more battery.
- **WorkManager** would be a new dependency, schedules delays rather than times of day, may defer work for long
  periods and adds its own database and initializer.
- **Inexact alarms that may fire in Doze** (`setAndAllowWhileIdle`) need no permission and usually fire within
  minutes of the requested time.

A nudge to go training does not need minute precision.

## Decision

Use one framework `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, …)` alarm for the next occurrence of the chosen
time, every day. When it fires, the app decides from the active plan and today's weekday whether to show a
notification, then schedules the next alarm. The alarm is scheduled again at app start and after a reboot, a clock
or time zone change and an app update; after those events a reminder missed earlier the same local day is shown
late, at most once per day.

## Consequences

- No exact-alarm permission and no new dependency; the app asks only for `POST_NOTIFICATIONS` (Android 13+) and
  `RECEIVE_BOOT_COMPLETED`.
- A reminder may arrive a few minutes after the chosen time; the reminders card says so.
- Changes to the plans never need the alarm to be rescheduled; the cost is a short wake-up on rest days.
- Aggressive vendor battery managers may still delay or drop alarms; this is outside the app's control.
