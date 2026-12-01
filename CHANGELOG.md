# Changelog

All notable public changes will be documented in this file.

## v1.6.0 - 2026-12-01

- Markor: tapping a note opens it directly in Markor.
- Logseq (the file-based version): tapping a note opens the page in Logseq, for journals and pages alike; **+** opens today's journal or a new page. Logseq 2 keeps notes in a database instead of files, so it is not supported: the app says so and opens the notes as files.
- The first-launch guide asks which app you write notes in (only installed apps are offered), opens the folder picker where that app keeps its notes, and suggests Markor when no app on the phone can open Markdown. It is usable in landscape and the folder step is clearer.
- Settings, *Open notes with*, offers Markor and Logseq and warns when the chosen app is not installed.
- Widgets can be shrunk to a single row (GitHub #15): a short widget shows the first note as a compact card. Known limit: on a home screen rotated to landscape, a 2-row widget may also show the compact card.
- Very large folders: a widget shows at most 60 notes plus "+ N more notes" instead of failing with "Can't show content". A missing folder can be tapped to choose another. Notes you added from elsewhere (extra notes) are always kept.
- Each widget can show its own folder (free, for everyone): long-press a widget and choose *Reconfigure*, or use *Settings → Widgets*. A widget without a choice keeps showing the app's folder, so nothing changes until you pick one. A widget with its own folder shows only that folder (extra notes stay with the app's folder), and its **+** and fast note buttons write there too. The quick-note file is kept per widget. The access to a folder is given back only when neither the app nor another widget still uses it. Play build: `widget_folder_set` (`value` is `own` or `shared`).
- The question whether separate widgets for separate folders would be used is gone, since they exist now. In its place, the Play build asks once in settings (from the tenth visit, at most three times if nobody reacts) *How is the widget working for you?* with a thumb up and down, which opens the feedback form with the thumb chosen; `feedback_prompt` and `feedback_prompt_shown`. The foss build never asks. The feedback form (both builds) now offers a few quick reasons after a thumb, such as *Easy to set up* or *My notes don't show up*, next to the optional comment; the Play build sends them as short codes, never text. It scrolls as a whole on short screens.
- The two widgets have their own names in the widget picker (*Note cards*, *Note list*); card size, text size and colour names are translated.
- From 1.5.1 (never released, so first shipped here): the guide has a way out for people with no notes on the phone yet, **I don't have notes on this phone yet**, which creates a *Notes* folder in *Documents* with an example note (*Welcome to Notes Widget.md*) and opens the folder picker right in it. Nothing is created when the folder already holds Markdown files, and an existing note is never overwritten. Tapping a note with a missing notes app falls back to any app that opens the file, and only then says no app on the phone opens Markdown. The quick note texts now say new notes go to the top, below the title.
- From 1.5.1, Play build: `folder_picker_opened` and `folder_picker_closed`, `starter_offer_tapped` and `starter_folder` show where people drop out of the folder step, and every request for Google's review card ends with one `rate_native_finished` (`duration` is `timeout`, `error` or `gone` when Play does not answer). Sent only with your consent.

## v1.5.1 - 2026-11-11 (not released, included in 1.6.0)

- The first-launch guide has a way out for people with no notes on the phone yet: **I don't have notes on this phone yet** creates a *Notes* folder in *Documents* with an example note (*Welcome to Notes Widget.md*) and opens the folder picker right in it, so the widget has something to show. Nothing is created when the folder already holds Markdown files, and an existing note is never overwritten. No storage permission is needed.
- Play build: `folder_picker_opened` and `folder_picker_closed` (kind and place of the picker, picked or cancelled), `starter_offer_tapped` and `starter_folder` (created, existing or failed) show where people drop out of the folder step. Sent only with your consent.
- Play build: every request for Google's review card now ends with one `rate_native_finished`, also when Play does not answer in time or errors (`duration` is `timeout`, `error` or `gone`). When or how often the card is requested is unchanged.

## v1.5.0 - 2026-11-05

- An empty widget now says why. Looking into the folder (counting only, no note is read; at most four levels deep and about 2,000 items, hidden folders such as `.obsidian` skipped) tells apart notes that sit in subfolders, a folder without Markdown files, an empty folder and a folder the app can no longer read. The first-launch guide, the empty widget and settings show the matching sentence; for notes in subfolders the guide and settings offer **Pick a subfolder**, a list of the folders that hold notes of their own with their path and count, which opens the folder picker inside the one you tap.
- The widget still shows only the notes directly in the folder you picked.
- Fast Note Target can be cleared with "None, ask every time"; the fast note dialog then asks where to write. The app can create its own *Quick notes.md* (a numbered name when the file exists), offered first in settings and in the dialog, also in a folder without notes. Picking an existing file that already has content says first that new notes are added at its end and offers the Quick notes file instead. The picker states that nothing is overwritten.
- Play build: `folder_selected` carries what the folder held (`result`), `fast_target_set` says whether the target was an existing file, a created one or cleared (`kind`), and a question in settings asks whether separate widgets for separate folders would be used (`feature_interest`). The analytics events are sent only with your consent.
- Play build: that question is a banner at the top of settings, shown from the tenth visit to settings on, at most three times if nobody reacts, and as a line under the list of subfolders. Tapping "Yes, I'd use it" or "No thanks" stores one anonymous document (the feature, the answer, the app version and the server's time) in Firebase Firestore, once per installation and independent of the analytics switch, like the feedback form; closing it sends nothing. The foss build never asks.
- One coordinator now decides which dialog, review card or banner may appear, so at most one comes per visit and never next to another within days; the reporting question after a saved note now also keeps the three quiet days from the last dialog, and the rating dialog after a note stays away on the days the ★ Rate chip is on the widget.
- Git sync tells you when your git client can no longer reach the remote.

## v1.4.0 - 2026-11-02

- Widget settings can hide the add and fast note buttons at the bottom of the widget. Without them the bottom bar shrinks to the sync or rating chip, or goes away entirely, so the notes get the room. Works for both widget types; refresh and settings stay.
- Card Appearance has an "All cards" section: one size, text size and colour for every card. A card set up on its own keeps its look and can go back to the shared one with "Use the look of all cards". Nothing changes until you pick something.
- Release build: R8 now shrinks and obfuscates the use case and repository classes like the rest of the app.
- Play build: debug builds never send usage events, so test runs do not mix with real use.
- A first-launch guide replaces the setup banner in settings: a welcome screen, the reporting question (Play build only), picking the notes folder (with how many notes it holds and a warning when there are none), choosing whether the widget shows the add buttons, and adding the widget straight from the app where the launcher allows it, with the manual steps where it does not. The folder and the two choices cannot be skipped; the widget can be added later. Anyone who already has a notes folder never sees the guide.
- "Show add buttons" is now a section of its own at the very top of settings.

### Changed

- Rating requests follow a saved note, a quick note or a new one, no sooner than two days after the first start. The Play build first asks for Google's in-app review card, once; five days later the app's own dialog follows, with "Rate on Google Play" and "Later" (the foss build shows its own dialog first, with a GitHub star). "Later", or closing the dialog, brings it back once, ten days on; the second "Later" ends it. For a new note the dialog comes before the editor opens. Rating from anywhere ends all of it.
- The "★ Rate" chip on the widget first appears three days after the first start instead of seven; its windows after that are unchanged.
- Settings no longer open the feedback form on their own; "Send feedback" still opens it.
- The "Show add buttons", rating reminder and reporting switches in settings react to a tap anywhere on their row.
- Play build: the reporting question is the second step of the guide. Whoever has not answered yet, such as people who updated, is asked on a later visit to settings or right after a saved quick note, the reporting question before the rating, and never again once answered.

## v1.3.1 - 2026-10-21

- Fast notes: choose bullet or checkbox right in the fast note dialog; it is the same setting as in settings.
- Fixed: the fast note and new note dialogs could bring the settings screen to the front when settings were left open in the background.
- Fixed: a note whose first heading repeats its file name showed the title twice on the widget card.
- Play build: the reporting question now appears as soon as you return to settings after adding the widget, and switching reporting on or off in settings counts as the answer.
- Settings: optional sections are marked as optional, and the fast note target now comes right after the notes folder.
- The "What's new" dialog also appears for people updating straight to 1.3.1.

## v1.3.0 - 2026-10-20

- Widget background: pick a colour (System, card pastels, Graphite, Forest or a custom hex) and its transparency. The default is now 85 % opacity; buttons and chips switch to readable colours automatically.
- Fast notes can be added as checkboxes as well as bullets. Without a target file the fast note dialog asks which file to use instead of showing an error, also when the saved file was moved or deleted.
- A small rating chip appears on the widget for two days at a time, at most three times, and never while sync needs attention. It opens a short dialog with links to rate the app or suggest an idea, and can be turned off in settings.
- Play build: the Google Play rating dialog now only appears after a quick note is saved, never when settings open.
- Settings can ask once what would make the app better: thumbs up or down and a short text. The Play build stores the answer anonymously in Firebase Firestore (EU); the foss build opens a GitHub discussion instead.
- After an update, a one-time "What's new" dialog lists the changes. All automatic dialogs share one rule: at most one per visit, at least three days apart.
- Play build: the reporting question now comes after setup instead of on first launch, with shorter text. Nothing is collected before the answer, and crash reports have file paths removed before they are stored.
- The app is now also in Russian, Brazilian Portuguese, Italian and Ukrainian, and on Android 13+ settings link to the per-app language setting.
- Usage events for features and settings (action names and chosen options only), sent only with consent.
- Fixed: the settings screen kept redrawing because of the moving logo, which wasted battery; the logo now stays still.
- Fixed: the fast note dialog could freeze while the keyboard opened.

## v1.2.1 - 2026-10-12

- Fixed: after picking a different notes folder, the widget kept showing the old folder until a manual refresh or the next periodic update. It now redraws right away. Reported on Reddit.

## v1.2.0 - 2026-10-12

- Extra notes: single Markdown files from anywhere on the device can be added to the widget one at a time, next to the notes from the folder. Removing one, by swiping either way or with its remove button, only takes it off the widget and never deletes the file. A file that is already in the notes folder, or is not a `.md` file, is refused with a message.
- A file that was added and later moved or deleted is skipped on the widget and marked as not available in settings.
- Play build: five days after it first runs, the app may ask Google Play to show its rating dialog after a quick note is saved or when settings open, at most every 90 days. Settings also have a "Rate on Google Play" link. The foss build has neither.
- Fixed: once a single file had been granted, the sync chip could report the git repo as unreadable.

## v1.1.0 - 2026-09-04

- New notes are created directly in the selected folder instead of being asked of Obsidian — a note could previously land in the vault root when the vault couldn't be located, reported on Reddit and reproduced by granting access to a subfolder only.
- Choose how a tapped note opens: Obsidian, the device's default Markdown app, or ask every time.
- Fixed: deleting a note that no longer existed kept failing with the same error on every retry instead of just disappearing from the list.
- Fixed: swiping a note to delete it could remove the wrong file after the list changed.
- Fixed: the widget could stop redrawing after its first refresh until something restarted the app process.
- Tagged releases now publish as drafts, so a signed build can be installed and checked before anyone else sees it.

## v1.0.0 - 2026-09-02

Initial public MVP.

- Local-first Android widget for selected Markdown folders.
- Markdown preview for headings, links, lists, task checkboxes, and strikethrough.
- Per-note card height, text size, color, and manual order.
- Fast note append flow for a selected Markdown file.
- Obsidian URI integration for opening existing notes and creating new notes.
- Bottom action bar in the widget: add note and fast note buttons no longer overlap the note cards.
- Git sync indicator in the bottom bar, read from the vault's `.git` metadata: last pull/commit, stuck merge or rebase, and unpushed work. Client-agnostic (CLI git, obsidian-git, Git Sync); tap opens settings with the full status. Can be switched off for non-git sync setups.
- Second widget: a compact list of note names, sharing the data, actions and sync chip with the card widget.
- Automatic refresh when the notes folder changes, instead of waiting for the periodic update.
- Note management in settings: rows collapse to one line, notes can be deleted (with confirmation) and reordered by dragging.
- Notes are opened in the correct Obsidian vault: the vault is detected from `.obsidian` and the path is resolved relative to its root. Previously a subfolder name was passed as the vault, so Obsidian silently opened the last note instead.
- Newly added notes appear at the top of the widget rather than below the fold.
- GitHub Actions release pipeline for signed APK releases.
