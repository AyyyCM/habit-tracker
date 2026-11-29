# Habit Tracker

Language for the habit-tracking app: what a habit is, how days are marked, and what the colors mean.

## Language

**Habit**:
A recurring behaviour to track, with a **Kind**, a **Daily target**, a **Tally step**, and a carrot/stick motivation pair.
_Avoid_: routine, goal (alone)

**Kind**:
Whether the habit is built up (do more of it) or weaned off (do less of it).
_Avoid_: type, mode

**Daily target**:
The per-day goal. Drives the calendar cell color for build habits and the goal line on the graph; for wean habits any fail is a lapse regardless of target.
_Avoid_: quota, goal (alone)

**Tally step**:
The units added to a day each time its cell is tapped (e.g. 10 for a "10-minute meditation" tally).
_Avoid_: increment, unit size

**Day mark**:
What a calendar cell shows for a day: a tick (✓) for a green day, a cross (✗) for a red day, or a count (the tally / fail count).
_Avoid_: entry, value, stamp

**Lapse**:
A red day — a build day with no tally or an explicit ✗ mark, or a wean day with a fail tally (shown as ✗ plus the count).
_Avoid_: fail, miss, strike

**Motivation / Deterrent**:
The carrot and stick attached to a **Habit**: why you want it (motivation) and what happens if you don't (deterrent).
_Avoid_: note, reason, description
