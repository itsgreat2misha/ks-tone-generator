# Security Policy

## Reporting a vulnerability

Please report security issues privately through GitHub's private
vulnerability reporting on this repository (Security > Report a
vulnerability) instead of opening a public issue.

## Trust model

Tone Generator plays synthesized sounds on the kiosk it is installed
on. It is designed for a trusted home network and a trusted Home
Assistant instance.

- The plugin declares the `entities`, `ha` and `host.read`
  capabilities (the last one only to learn the kiosk's own device
  name for event targeting). It requests no microphone, camera or
  network access of its own, opens no listeners, and stores no
  credentials. Its only data flow is Home Assistant -> Kiosk
  Satellite -> plugin (events and switch commands) and plugin ->
  Home Assistant (entity states).
- Anyone who can sign in to Home Assistant can fire the
  `ks_tone_pattern` / `ks_tone_stop` events or toggle the pattern
  switches, and an event with no `target` plays on every kiosk with
  the plugin installed. Only install it on kiosks where that is
  acceptable, and use `target` to limit which kiosks respond.
- Patterns play on the Android alarm stream at up to its full
  volume, and a sweep phase with `cycles: 0` sounds until it is
  stopped. Treat the ability to trigger a pattern as the ability to
  make noise on that kiosk.
- A volume override temporarily sets the alarm stream level for the
  run; the level in effect before the run is restored when the run
  ends or is stopped.
