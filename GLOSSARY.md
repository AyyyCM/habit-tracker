# Habit Tracker

Language for the habit-tracking app: what a habit is, how days are marked, and the emoji that represents each habit.

## Language

**Habit**:
A recurring behaviour to track, with an **Emoji**, a **Kind**, a **Daily target**, a **Tally step**, and a carrot/stick motivation pair.
_Avoid_: routine, goal (alone)

**Emoji**:
The single emoji that represents a **Habit** in the drawer, titles, and pickers (picked from a palette or typed freely when creating/editing).
_Avoid_: color, icon, avatar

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
What a calendar cell shows for a day: always the day's tally count (0 for an explicit lapse or a wean "true" day); the cell's color carries the status (green / light green / red) — never a tick or cross.
_Avoid_: entry, value, stamp

**Tally stats**:
The sums shown under the calendar: the **Daily target** plus the tally for the current week (Monday-first), month, year, and all time.
_Avoid_: totals, counters, summary

**Weekly target**:
The per-week goal shown on the **Week page** ("two gym sessions a week", "50 pages a week"). 0/unset means the **Daily target** × 7.
_Avoid_: weekly quota, weekly goal (alone)

**Week page**:
The "Weekly tasks" section in the burger menu (not part of the year/month/graph view cycle): a single list of every habit as a **pill** whose background fill is the current week's progress — the pill itself is the loading bar, so the page has no top boot bar. Tap a pill to add one tally to today; long-press to undo.
_Avoid_: weekly view, tasks page

**Brush**:
The marking tool picked in the bottom paint tray — green **✓ tick**, red **✗ cross**, or the **rubber** eraser (clears a day back to N/A). Tapping a day cell applies the selected brush.
_Avoid_: pen, tool, mode

**N/A day**:
A day with no mark at all — tapping a day cell with the eraser brush resets it to N/A, undoing a misclick so the day can be ticked off properly afterwards.
_Avoid_: empty day, cleared day, reset

**Lapse**:
A red day — a build day with no tally or an explicit ✗ mark, or a wean day with a fail tally (shown as ✗ plus the count).
_Avoid_: fail, miss, strike

**Motivation / Deterrent**:
The carrot and stick attached to a **Habit**: why you want it (motivation) and what happens if you don't (deterrent).
_Avoid_: note, reason, description
