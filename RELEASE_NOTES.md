# v1.6.0

- Tap a note to open it in Markor or Logseq (file-based Logseq; Logseq 2 keeps notes in a database and opens as files)
- The guide asks which app you write notes in, opens the folder picker where it keeps them, and can create a Notes folder with an example note if you have none yet
- Widgets can shrink to a single row (Closes #15)
- Each widget can show its own folder: long-press it and choose Reconfigure, or use Settings → Widgets
- A huge folder no longer breaks the widget: it shows 60 notes and counts the rest
- Play build: counts where people leave the folder step and whether Google's review card ran (consent only)

Two builds: `foss` has no `INTERNET` permission, `play` adds analytics and crash reporting that are
off until you agree, plus the optional feedback form. Take `foss` unless you want to send reports.

Android 11+. GPL-3.0, as is, without warranty.
