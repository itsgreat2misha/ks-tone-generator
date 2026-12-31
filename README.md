# Tone Generator for Kiosk Satellite

A Kiosk Satellite plugin that generates and plays precise tone
patterns on the kiosk: entry-delay beeps for an alarm panel, a
disarm confirmation, test tones, and a looping generated siren.
Patterns run locally on the device once triggered. Every
sound is synthesized; the plugin plays no audio files.

## Why

Repeating a sound at an exact cadence from Home Assistant does not
work: every announcement call takes a network round trip, so a
one-second spacing arrives stretched, and announcements take over
the satellite's screen for the whole playback. This plugin moves
the pattern onto the device. Home Assistant sends one command; the
plugin schedules and plays the entire pattern itself.

## Saved patterns (switches)

The plugin's **Tone patterns** setting is a list you edit in Kiosk
Satellite's plugin settings (on the kiosk or in Remote Admin). Each
row is one saved pattern:

| Row field | Meaning |
| --- | --- |
| Name | Display name. Required. |
| Enabled | Only enabled rows are published to Home Assistant. |
| Pattern | The pattern in the compact encoding described below. Required. The pattern field in the row editor shows the syntax for reference. |
| Volume override % | A number, 0-100. 0 (the default) means no override: the pattern plays at the kiosk's current alarm stream volume. 1-100 sets the alarm stream to the given volume instead during playback, and the previous level is restored afterwards. |
| Loop until stopped | When on, the pattern repeats until it is switched off. Use it for a siren. |

Every enabled row is published as a Home Assistant **switch** on
the kiosk's device, named after the row. Turning the switch on
starts the pattern; turning it off stops it.

Only one pattern plays at a time. A start request that arrives
while another pattern is playing stops the current pattern and
starts the new one instead. Starting the pattern that is already
playing restarts it from the beginning.

Deleting or disabling a row removes its switch in Home Assistant.

The list holds at most 30 patterns, and each pattern string is
limited to 512 characters; Kiosk Satellite rejects a save that
exceeds either limit.

### Playing from the plugin page

Saved patterns can also be played without Home Assistant. The
plugin's settings page has a **Pattern to play** picker (it lists
the enabled saved patterns), a **Play** button under it, and a
**Stop** button under that. Pick a pattern, press Play, and it
plays on that kiosk.

The plugin also declares two commands, shown under **Actions**:
**Play selected pattern** (plays whatever the picker has
selected, the same code path as the Play button) and
**Stop the current tone pattern**.

## Pattern encoding

A pattern is a list of phases separated by `;`. Two phase kinds:

- **Tone phase:** `freqHz:beepMs:pauseMs:repeats` — a sine beep of
  `beepMs` milliseconds, followed by `pauseMs` of silence, repeated
  `repeats` times. The pause is the gap before the next beep or
  phase; the pause after the very last beep of the pattern is not
  played.
- **Sweep phase:** `sweep:lowHz:highHz:cycleMs:cycles` — a
  phase-continuous sine whose frequency glides from `lowHz` up to
  `highHz` and back over `cycleMs`, repeated `cycles` times.
  `cycles` of 0 repeats until stopped. A siren wail is a sweep.

A sweep with `cycles` of 0 never ends, so any phases after it in
the same pattern never play: put an endless sweep last.

Examples:

```
1046:200:3800:5;1568:200:800:10
```
An alarm entry delay: five slow beeps, then ten faster, higher
beeps.

```
1568:120:30:1;2093:220:0:1
```
A two-tone disarm confirmation: a short high blip and a slightly
longer, higher tone right after it.

```
sweep:650:1450:5000:0
```
A generated siren wail: the tone glides between 650 and 1450 Hz
on a five-second cycle, until stopped.

```
1046:200:3800:5;1568:200:800:10;sweep:650:1450:5000:0
```
Phases can be combined: here the entry-delay beeps end in a
siren.

## Events (ad-hoc patterns)

The plugin also subscribes to two Home Assistant events through
Kiosk Satellite's Home Assistant connection. Fire them from an
automation or script with the `event` action (Developer Tools >
Events works too). Saved-pattern switches are the better path for
anything recurring: an event takes a few seconds (about 3 in
practice) to reach the device through the subscription, while a
switch command rides the direct device connection.

Both events accept an optional `target`: a kiosk device name, or
a list of names, as the name is configured in Kiosk Satellite
(matching is case-insensitive and treats spaces and punctuation
as underscores, so `Living Room` and `living_room` are the same
target). A kiosk reacts only when the target is absent — meaning
every kiosk with the plugin and an HA token — or includes its
own name.

Anyone who can sign in to Home Assistant can fire these events
or toggle the pattern switches, and an event with no `target`
plays on every kiosk with the plugin installed. Only install it
on kiosks where that is acceptable, and use `target` to limit
which kiosks respond.

### `ks_tone_pattern`

Starts a pattern. If a pattern is already running, it stops and
the new one starts instead. All fields are optional except
`pattern`.

| Field | Type | Meaning |
| --- | --- | --- |
| `pattern` | string | The pattern in the compact encoding (see Pattern encoding above). Required. |
| `volume_pct` | number | Pattern volume (see Volume). Omit it, or set 0, for no override: the pattern plays at the device's current alarm stream volume. 1-100 plays at that percent of the alarm stream maximum instead. A value outside 0-100 rejects the event, like an invalid pattern. Default 0. |
| `start_at` | number | Epoch milliseconds. The pattern waits until this wall-clock time before making any sound, so several kiosks given the same `start_at` begin together (as closely as their clocks agree). Omit or set in the past to start on receipt. |
| `target` | string or list | Optional. Restricts which kiosks play (see above). |

Example, showing every field (an alarm entry delay: five slow
beeps, then ten faster, higher ones):

```yaml
action: event.fire
data:
  event_type: ks_tone_pattern
  event_data:
    pattern: "1046:200:3800:5;1568:200:800:10"
    volume_pct: 30
    start_at: 1798761600000
    target: "Living Room"
```

### `ks_tone_stop`

Stops any running pattern immediately and restores the alarm
stream volume. Its only data field is the optional `target`.

```yaml
action: event.fire
data:
  event_type: ks_tone_stop
  event_data:
    target: "Living Room"
```

## Volume

Patterns play on the Android **alarm stream**, not the media
stream. Before a run that uses an override, the plugin
records the current alarm stream level, then sets the level the
override asks for; when the run ends or is stopped, the recorded
level is restored. This mirrors how Kiosk Satellite's own alarm
ringing handles the alarm stream. A volume of 0 uses no
override at all, whether it is a saved pattern's Volume override
or an event's `volume_pct` (set to 0 or omitted): the alarm
stream is never touched and the pattern plays at whatever level
the device already has.

## Status in Home Assistant

The plugin publishes one text sensor on the kiosk's device:
**Tone status**. It reads `Playing "<pattern name>"` while a
saved pattern plays (ad-hoc event patterns read
`Playing "ks_tone_pattern"`). While a pattern with a `start_at`
waits for its start time it reads `Scheduled "<pattern name>"`
(`Scheduled "ks_tone_pattern"` for an event pattern), and
otherwise shows the run state: Idle or Error. An invalid event
pattern leaves Tone status at Error until the next successful
run.

## Installation

### Community Plugins (Recommended)

Tone Generator is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=itsgreat2misha/ks-tone-generator)

Or search for `Tone Generator` in **Settings > Plugin Manager > Browse plugins** in Kiosk Satellite.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/itsgreat2misha/ks-tone-generator` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.

The plugin declares the `entities`, `ha` and `host.read`
capabilities (the last one only to learn the kiosk's own device
name for event targeting). It opens no windows and requests no
microphone, camera or network access of its own.

## Building

The build is script-driven (Python + `javac` + `d8`), not Gradle.
You need a JDK (17 or newer) and an Android SDK with a platform and
build-tools installed, pointed to by `ANDROID_HOME` (and `JAVA_HOME`
if your JDK is not on `PATH`).

```sh
python3 tools/build.py   # package into dist/
```

## Development

Tone Generator was developed with AI agent assistance. Every
change was reviewed by the project owner, who is the responsible
human for this code and its releases.

## License

Apache-2.0. See [LICENSE](LICENSE). The bundled plugin SDK under
`sdk/` is also Apache-2.0, from the Kiosk Satellite project, and
keeps its own license headers.
