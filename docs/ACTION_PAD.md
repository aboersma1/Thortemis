# Action Pad: developer guide

How the second-screen action pad works, and how to review it. Keep this file in step with the code (see `CLAUDE.md`).

## Big picture

The pad is a button panel for a handheld's second display, shown while streaming. It sits on top of Artemis (a Moonlight fork) and lives in `com.limelight.ui`, with small hooks in `Game.java`, `ExternalDisplayControlActivity` and the preferences.

A touch becomes a keystroke on the host in five steps:

1. `ExternalActionPadView` draws tabs and buttons, built by `PadKit` from the current theme and settings.
2. A button tap calls `PadInput`, which decides what to press: the key, any armed Shift/Ctrl/Alt, a macro, or a mouse button.
3. `PadInput` sends the result to a `KeySink` (`sendKey`, `sendMouseMove`, `sendMouseButton`, `sendMouseScroll`).
4. `ConnectionKeySink` is the real sink. It forwards to `NvConnection` and does nothing when no stream is running.
5. Moonlight carries the event to Apollo/Sunshine as a Windows virtual-key code.

Both display paths use the same view. `Game.java` puts it on the secondary display through `ActionPadPresentation`; `ExternalDisplayControlActivity` hosts it as a normal screen.

Customisation lives in `PadConfig`: per-button key, name, colour, hidden flag and order, saved as text in the app preferences and applied on top of the defaults in `ActionPadKeyMap`. The defaults are never modified.

## File map

All in `app/src/main/java/com/limelight/ui/`. "Pure" means plain Java with no Android imports, so it is unit-tested without a device. Line counts are approximate; update them when they drift a lot.

| File | Lines | Kind | Job |
| --- | --- | --- | --- |
| `ActionPadKeyMap` | 501 | Pure | Default layout: pages (including Replies), number row, extras, key picker list, Windows VK constants, chat macro keys (with Shift), tab on/off rule |
| `PadConfig` | 202 | Pure | The player's changes (key, name, colour, hidden, order, chat text), saved and loaded as text |
| `PadInput` | 334 | Pure | Press logic: modifiers, combos, chat macros, mouse buttons, hold, scroll, release-all |
| `ActionPadTheme` | 91 | Pure | The 15 colour themes |
| `ActionPadSettings` | 271 | Android prefs | Reads every setting once; saves config and 3 profiles, and cycles through them |
| `WhatsNew` | 40 | Android UI | The "What's new" dialog, shown once per version and from Settings |
| `PadKit` | 253 | Android UI | Shared factory for buttons, colours and sizes; refresh callbacks |
| `ExternalActionPadView` | 483 | Android UI | Main view: tabs, pages, extras panel, chat flow, rebuild |
| `PadTouchpad` | 206 | Android UI | Mouse tab: touchpad, Left/Hold/Right, scroll strip |
| `PadKeyboard` | 307 | Android UI | Keyboard tab and the typing capture used for rename and chat; builds whichever layout is chosen |
| `PadKeyboardLayouts` | 134 | Pure | The three keyboard layouts as text rows, and which key code each named key sends |
| `PadEditor` | 528 | Android UI | Customize screen: tabs on/off, remap, rename, recolour, hide, reorder, chat text, profiles, theme, fade time, keyboard layout |
| `PadSwipe` | 200 | Pure | Swipe typing: word list parsing and the decoder that matches a finger path to words |
| `PadWordTracker` | 45 | Pure | Follows the word being typed (letters, capitalisation) so the strip can offer completions |
| `PadSwipeSuggestions` | 42 | Pure | The swiped word and its alternatives, and swapping one for another |
| `PadSwipeLayer` | 150 | Android UI | The keyboard's letter layer when swiping is on: takes over a travelling touch, draws the trail, hands the path to the decoder |
| `PadSwipeDictionary` | 52 | Android | Reads `assets/swipe_words.txt` and `swipe_wow.txt` once, on a background thread |
| `PadTabOptions` | 127 | Plain Java | Per-tab name and right-side choice (numbers, nothing, another page), saved as text |
| `PadBounce` | 40 | Plain Java | The bouncing box of the screen saver: stays in the rectangle, says when it hits a wall |
| `PadEmbers` | 77 | Plain Java | Rising, fading dots for the Embers saver style (positions as fractions of the screen) |
| `PadIcons` | 228 | Android UI | Line icons for Interface and Utility buttons, drawn in code |
| `PadSaverView` | 174 | Android UI | Black cover, optionally with the bouncing Thortemis mark, a drifting clock, or embers |
| `PadDimmer` | 122 | Android UI | Fades the pad after idle time; second stage calls the screen saver after 60/120/180 s |
| `ActionPadPresentation` | 41 | Android UI | The window on the secondary display |
| `ConnectionKeySink` | 54 | Glue | Sends pad events through `NvConnection` |

Outside that folder:

- `Game.java`: shows the presentation once the stream is connected and hides it when the stream ends.
- `utils/ExternalDisplayControlActivity.java`: hosts the same view as a screen.
- `preferences/PreferenceConfiguration.java`: the `enableActionPad` switch.
- `res/xml/preferences.xml`, `res/values/strings.xml`, `res/values/action_pad_arrays.xml`: settings screen, text and option lists.

## Suggested review order

Start with the pure logic, where bugs hurt most and the tests help. Finish with the Android UI, the least verified part.

1. **`ActionPadKeyMap`**: skim the data. Each `Slot` has a stable `id` (its default label) that remaps and saved profiles depend on.
2. **`PadConfig`**: `resolve`, `serialize`, `parse`. Check how bad or old saved text is handled and that an unknown id cannot crash the pad.
3. **`PadInput`**: the core. Armed versus locked modifiers, one-shot release, isolated buttons suspending armed modifiers, `releaseAll`. Key question: can any sequence leave a key held on the host?
4. **`ConnectionKeySink`** and the `KeySink` interface: every send must be null-safe when the stream is gone.
5. **`PadKit`**: how `addRefresher` and `forget` keep modifier highlights in sync. Look for callbacks leaked after a rebuild.
6. **`ExternalActionPadView`**: `rebuild`, the tab list, the chat keyboard flow with `chatReturnTab`, `releaseAll` on hide.
7. **`PadTouchpad`**: drag maths (fractional remainder carried between events), tap versus drag, two-finger tap, scroll strip.
8. **`PadEditor` and `PadKeyboard`**: the largest UI surface. Every edit must save and redraw the same button screen; rename capture must hand typing back.
9. **`Game.java` and `ExternalDisplayControlActivity`**: show/hide timing, and key release on both stream end and activity stop.

To see everything this work changed: `git diff c5cf27f wow-action-pad`.

## Key design decisions

- **Pure logic split from Android UI.** `PadInput`, `PadConfig` and `ActionPadKeyMap` import nothing from Android and run in plain JUnit, with a fake sink and scheduler.
- **One sink interface.** The pad never touches `NvConnection` directly. Tests, the editor (which uses a silent input) and both host screens plug in through `KeySink`.
- **Stable button ids.** Remaps are stored against a button's default label, not its position, so reordering or hiding never breaks a saved change. Cost: renaming a default label in code orphans saved changes.
- **Defaults are never edited.** `PadConfig` is a list of overrides, so "reset button" just deletes an override.
- **Settings read once.** `ActionPadSettings.load` snapshots every preference when the view is created. Changes in the settings screen apply the next time the pad is created. The editor can change the theme, fade time, keyboard layout and which tabs are on live: it saves them, then `rebuild()` re-applies them (and rebuilds the tab list, staying on the same tab if it is still there).
- **Keyboard keys have no dead gaps.** Each key sits in a cell that fills its share of the row edge to edge; the 3 dp visual gap is the key's margin inside the cell. A touch that lands in the gap is passed to the key (`PadKeyboard.cell`), moved into the key's own coordinates and clamped to its edge. The Two layers frame is fixed: Shift left and Backspace right of row 4, the layer key left and Enter right of row 5, on both layers (a test checks it).
- **Tab settings.** `PadTabOptions` (pref `action_pad_tab_options`, one `id<TAB>name<TAB>side` line per changed tab) holds a tab's name (max 12) and its right side: `numbers` (default), `hidden`, or another ordinary page id. Only ordinary key pages choose a side; Target always keeps the numbers, full-screen pages, Mouse and Keyboard have none. `showTab` fills the number block, nothing, or `sideHost` (another page's buttons in columns of up to seven; the page may belong to a tab that is turned off). With nothing on the right the page spreads over 2 to 4 columns. In side-by-side mode the combined "Pages" tab ignores the options. Editing is in `PadEditor.showTabSettings`; a rename uses the pad's own keyboard like the message editor.
- **Icons.** With Button labels set to Icons, `PadKit.keyButton` swaps the text of any slot whose stable id is in `PadIcons` for an `ImageSpan` icon (so it stays centred), at 28 dp times the label scale. The words stay as the content description. Renamed buttons keep their icon (the id is the default label).
- **Screen saver.** `PadDimmer` has a second idle timer (`saverMs`, `ActionPadSettings.SAVER_SECONDS` = off/60/120/180, pref `list_action_pad_saver`, set in `PadEditor`, live via `rebuild()`). On sleep `ExternalActionPadView` releases held keys and shows a solid black child view on top. The next touch wakes it and `dispatchTouchEvent` swallows that whole gesture (DOWN to UP) so it presses no button. A finger held down never counts as idle. Disabled whenever dimming is disabled (host screen dims itself). Unlike the fade, the saver is fully black, which is what protects an OLED; the whole pad background goes black too, so the padding does not stay lit. `ActionPadSettings.saverStyle` (pref `list_action_pad_saver_style`; the 1.0.12 logo checkbox is read once as a fallback) picks what `PadSaverView` draws: nothing (black); Bouncing logo, our own THORTEMIS wordmark in a box that moves at 55 dp/s and changes colour at each wall (`PadBounce`); Clock, dim grey time (24-hour or 12-hour as the phone is set) drifting at 9 dp/s with the same `PadBounce`; or Embers, 28 dots from `PadEmbers`. The view redraws about 30 times a second. It is not the WoW Forever or Blizzard logo, which we do not copy.
- **Suggestion strip.** With the beta setting on, `PadKeyboard` reserves a 44 dp strip of three slots above the keys so the layout never changes. `PadWordTracker` follows the letters typed on the keyboard tab (hooked through `PadKit.keyButton`'s `onPress`, called before the key goes down so armed Shift is still armed); Space, Enter, digits, arrows, Esc and Ctrl/Alt shortcuts reset it, Backspace trims it. While it holds a word the strip shows `Dictionary.complete` results; tapping one calls `PadInput.replaceWord` (Backspace for what was typed, then the whole word and a space, capitalised as typed). After a swipe the strip shows `PadSwipeSuggestions`: the typed word dimmed and two alternatives for five seconds. It cannot see the game's chat box, so it can be wrong after the cursor moves or text is pasted.
- **Swipe typing is a beta behind a toggle.** `PadSwipe` ranks dictionary words by the average distance between the finger's path and each word's ideal path through its letter centres (both cut into 32 points, measured in key rows so screen size does not matter), plus a small cost for rare words; only words starting and ending near where the finger landed and lifted are tried. `PadSwipeLayer` intercepts a touch that starts on a letter and travels 18 dp. Because a tap cannot be told from a swipe on touch-down, letters type on lift while the setting is on (`PadKeyboard.swipeLetter`). `PadInput.typeWord` types the word and a space with the same 35 ms spacing as macros; armed Shift capitalises the first letter, locked Shift all of them, Ctrl and Alt are let go. The word list is the top 30,000 words of wordfreq (CC BY-SA 4.0, credited in the README) in `assets/swipe_words.txt`, commonest first, plus about 600 MMO terms and chat shorthand in `swipe_wow.txt`. Only the Keyboard tab's first layer swipes.
- **Channel openers.** Party, Guild, Raid, Say and Yell on the Chat page are macro slots that also have `opensKeyboard`: `PadInput` types Enter and the prefix (`/p `) without the closing Enter, and the view brings up the keyboard on release. Their text is fixed, so the editor does not offer Edit message for them. The Chat page is two columns of seven (`MAX_PAGE` is 14); the view splits any page of more than eight buttons in half, so hiding a button moves the split.
- **Paddles page.** `paddles` is a full-width page (like Replies: no number block) with `Page.rows` = 2, so its 8 buttons make four columns of two, laid out E1 L4 R4 E2 over E3 L5 R5 E4 (the list runs down each column: E1 E3 L4 L5 R4 R5 E2 E4). Replies keep the default 6 rows. It is hidden by default like F-Keys (`ActionPadSettings.HIDDEN_BY_DEFAULT`; players who already saved a tab list simply do not have it until they turn it on). Controller Forever lets a paddle that Windows cannot see be a keyboard key instead; its page suggests F13 to F16 in Steam and F9 to F12 in Xbox Accessories but names no key per button, so the defaults are our own. 1.0.14 to 1.0.16 sent F13 to F20, which the addon did not learn (cause unknown: Apollo, Windows or the addon); 1.0.17 sends Numpad 1 to 8 (L4 R4 L5 R5 E1 E2 E3 E4), which depends on NumLock being on at the PC (Walk / run already uses Numpad /). Untested on a real PC. G1 to G5 were in 1.0.14 and removed in 1.0.15 at the player's request. The key picker has F13 to F24 and ScrLk. Whether Sunshine/Apollo passes F13 to F20 through to Windows is untested.
- **Moved buttons.** In 1.0.13 Interface lost System, Achievements and Bags and gained Follow (a `/follow` macro), Hide UI and Sit / stand, which moved over from Utility so no button id is used twice (`everyButtonIdIsUniqueAcrossAllPages`). A player's saved edits are keyed by id, so a renamed Hide UI keeps its name; edits for the removed buttons are ignored. Chat lost Sit, Follow and Dismount and gained Cheer, Bow and Laugh so both columns still hold seven.
- **Full-screen pages.** A `Page` with `fullWidth` (Replies) hides the modifier row and number block and lays its buttons out in rows of 6 (`FULL_PAGE_ROWS`), up to 24 (`MAX_FULL_PAGE`). In side-by-side mode it keeps its own tab. Other pages stay at 12.
- **Tabs on/off share one preference.** The Edit screen's Tabs chips and Settings, Action pad tabs both read and write `multi_action_pad_tabs`. `ActionPadKeyMap.toggledTabs` keeps display order and refuses to turn off the last tab. A saved tab list from before Replies existed gets Replies added once (`action_pad_tabs_version`).
- **Chat text is an override too.** A Replies or Chat command button's text (not a channel opener's) is stored like a rename (an optional eighth field on its `E` line, so lines from 1.0.3 still load). `macroKeys` types letters in either case, digits, space and the on-screen keyboard's punctuation; a character that needs Shift carries `MACRO_SHIFT`, and `PadInput` holds Shift around it. Text a button cannot type is ignored and the default is used.
- **Plain preferences, text-serialised config.** No database or JSON library; the format is hand-rolled (tab-separated lines).
- **minSdk 21, Java 11.** Main code avoids newer APIs such as `Map.getOrDefault`.
- **Shared presses are counted.** Mouse buttons use hold counts, so tapping Left while Hold is on does not release the held button.

## Tests

147 plain JUnit tests in `app/src/test/java/com/limelight/ui/`:

| Test file | Tests | Covers |
| --- | --- | --- |
| `PadInputTest` | 21 | Modifiers, combos, macros (including Shift around capitals), mouse hold, and a 300-seed fuzz that checks no key is left stuck |
| `PadConfigTest` | 20 | Set, move, hide, reset, and save/load including bad input |
| `ActionPadKeyMapTest` | 34 | Layout data is consistent: unique ids, valid key codes, picker list |
| `ActionPadThemeTest` | 6 | Theme list matches the settings arrays; text is readable on each theme |
| `ActionPadSettingsTest` | 9 | Which profile the Profile button loads next; fade and tab choices match the settings screen; saver choices |
| `WhatsNewTest` | 2 | When the notes show |
| `PadSwipeTest` | 15 | Decoder finds clean and sloppy swipes (accuracy floor on 400 real words), contractions, game words, ignores taps, runs fast |
| `PadTabOptionsTest` | 8 | Names, sides, Target locked, full-screen tabs, junk text |
| `PadEmbersTest` | 3 | Embers stay on screen, rise and respawn, fade at the edges |
| `PadBounceTest` | 4 | Stays in bounds, turns at walls, long pause, oversized box |
| `PadIconsTest` | 2 | Every Interface and Utility button has an icon |
| `PadWordTrackerTest` | 6 | Letters, apostrophes, backspace, reset, capitalisation memory |
| `PadSwipeSuggestionsTest` | 4 | Typed word, alternatives, swapping back and forth |
| `PadKeyboardLayoutsTest` | 13 | Every key in every layout is known, rows fill the width, nothing is unreachable, `/` is on every layout's first layer |

```
./gradlew testNonRoot_gameDebugUnitTest --tests 'com.limelight.ui.ActionPad*' --tests 'com.limelight.ui.Pad*'
```

Not covered: every Android view (`ExternalActionPadView`, `PadTouchpad`, `PadEditor`, `PadKeyboard`, `PadKit`, `PadDimmer`), the scroll strip, `ActionPadSettings`, and the `Game.java` wiring. The older `StreamViewCommitTextTest` is not part of this work and needs network access to run.

## Risks and gaps before release

- **The new UI has had little device testing.** Editor, keyboard tab, chat flow, extras, side-by-side mode and scroll strip compile and their logic is tested, but expect layout and touch bugs first.
- **Scroll direction is unconfirmed.** Dragging down should scroll down; the Reverse setting exists in case it feels wrong.
- **No format version in saved config.** A future format change needs a migration plan.
- **Renaming a default button label orphans saved changes.**
- **Settings changes apply on the next stream**, not live, except the ones made in Edit.
- **The suggestion strip is unproven on a device**, and has no next-word prediction or learning of your own words. It follows only keys pressed on the pad. Tapping a suggestion within about a third of a second of a swipe could interleave its Backspaces with the word still being typed; a finger cannot realistically do that.
- **Swipe typing is unproven on a device.** The decoder scores about 89% first and 98% in the top three on synthetic swipes (a test pins a floor), but real thumbs are sloppier, and the 18 dp start distance, 1.4 row edge radius and rarity weight are untuned guesses. Words outside the list (names, slang) come out as the nearest listed word. Letters type on lift while it is on.
- **Replies use the channel picked on the Replies tab.** The row along the top (Say, Yell, Party, Raid, Guild; `ActionPadSettings.replyChannel`, pref `list_action_pad_reply_channel`, default Say) puts its prefix in front of each reply when the button is built (`ExternalActionPadView.toChannel`). The pad cannot see which channel WoW is really on, so the prefix is always sent. A reply whose text plus prefix would not fit in 80 characters is sent without the prefix.
- **Turning off the Keyboard tab breaks Open chat.** It sends its key but has nowhere to show the keyboard. The editor says so next to the Tabs chips.
- **Release build is untested on a device.** It is signed with a private key kept outside the repo (see Releasing below) and shrunk with R8, which can strip code that only reflection uses.
- **Icon.** The launcher icon is still Artemis's.
- **Update links removed.** The Settings entries that linked to ClassicOldSong's releases are gone; add your own repo's links once it exists.
- **Licence.** Artemis and Moonlight are GPL-licensed; a public release must stay open source under a compatible licence with notices kept. Check this before publishing.
- **Style.** Mixed lambda and anonymous-class handlers and a few long methods in `PadEditor` and `ExternalActionPadView` are the likeliest review comments.

## Releasing

- The app id is `com.thortemis` (`com.thortemis.root` for the root flavor), so it installs beside Moonlight and Artemis.
- Bump `versionName` and `versionCode` in `app/build.gradle`, and update `whats_new_body` in `strings.xml` so the notes show on update.
- The keystore is never committed (`*.keystore` is git-ignored). Set `THORTEMIS_KEYSTORE`, `THORTEMIS_KEYSTORE_PASSWORD`, `THORTEMIS_KEY_ALIAS` and `THORTEMIS_KEY_PASSWORD`, then run `./gradlew assembleNonRoot_gameRelease`. Losing the key means users cannot update in place, so back it up.
