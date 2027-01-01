# Device test checklist (0.5.1 to 0.15.0)

These features are built and unit-tested but have never run on a phone.
Test them in order on one phone with Bluetooth headphones, after installing the
latest debug or release APK. Tick each box. Write anything wrong under "Found".
Start the next feature batch only after this list is done (CLAUDE.md: device-test first).

## 0. Smoke test (5 min)
- [ ] The app opens, Home shows a genre while music plays, and EQ changes are audible.
- [ ] The notification, the widget and the quick-settings tiles all show the same state.
- [ ] Pause, then Resume, from the notification. The sound changes both times.

## 1. "No correction" for headphones (0.5.1)
- [ ] On the Headphones screen, pick "No correction". The correction layer goes flat on the Sound layers graph.
- [ ] Disconnect and reconnect the headphones. "No correction" is still chosen.

## 2. Podcast and audiobook detection (0.5.3)
- [ ] Play a podcast in Pocket Casts, AntennaPod or Spotify podcasts. Home shows spoken audio and the Dialogue sound.
- [ ] Switch back to music. The genre EQ returns.

## 3. Learn genre from your fixes (0.5.4)
- [ ] Fix the genre of 2 songs by the same artist to the same genre.
- [ ] Play a third song by that artist. Home shows the learned genre.

## 4. Sound per app (0.5.5)
- [ ] In Settings → Sound → Sound per app, give one app a preset.
- [ ] Play audio in that app. The preset is used. Switch to another app. The genre EQ returns.

## 5. Export as GraphicEQ (0.5.6)
- [ ] From the EQ screen share sheet, choose "Save GraphicEQ". The file saves.
- [ ] Import that file back on the Headphones screen. The curve looks the same.

## 6. Undo (0.5.7)
- [ ] Pick a preset, drag a slider, then tap Reset. Undo three times. Each step goes back one change.
- [ ] One slider drag counts as one Undo step, not many.

## 7. Favourite-presets widget (0.5.7)
- [ ] Add the 4×1 widget. It shows your first 3 favourites.
- [ ] Tap one. The sound changes and that button is highlighted.
- [ ] Change favourites in the app. The widget updates within a few seconds.

## 8. Quiet hours (0.5.8)
- [ ] Set the phone clock to 10:59 pm (or wait for 9 pm to 12 am). Turn on Quiet hours with that start time and set the volume above 50%. Within a minute of the start time it drops to 50% and can't go higher.
- [ ] Turn it off. Your normal volume limit (or no limit) is back.

## 9. Tune by ear (0.5.8)
- [ ] EQ screen → menu → Tune by ear. A and B sound different at the same loudness.
- [ ] Finish all steps. The sliders move and the message says to tap Save. Cancel restores the old sound.
- [ ] Change the song halfway through. A and B still sound different, and the sliders don't move until the end.

## 10. Check EQify (0.5.9)
- [ ] Turn off notification access. Settings → Feedback → Check EQify shows a warning for song detection. Tap Fix, turn it on, come back: it's a tick.
- [ ] Play a song. The check names the app it heard it from.
- [ ] Tap Copy report and paste it somewhere. It has no song or artist names. Send feedback shows the same report.

## 11. More music apps (0.5.9)
- [ ] Play one song in each of JioSaavn, Gaana, Amazon Music, SoundCloud, Deezer and TIDAL that you have. Home shows the right title and artist.
- [ ] Sound per app lists them.

## 12. Night mode (0.6.0)
- [ ] With Balanced protection, set Settings → Sound → Night mode to On. On music with loud and quiet parts, the quiet parts are clearer and the loud parts softer. Off sounds as before.
- [ ] Choose Quiet hours with a schedule that covers now. It takes effect within a minute, and stops after the end time.
- [ ] Set Output protection to Safe. The row says it needs Balanced. Balance and the limiter still work after switching back.

## 13. Hearing check (0.6.0)
- [ ] On the phone speaker, Headphones → Add correction → Hearing check: Start is disabled.
- [ ] With headphones and music playing, start it. Music pauses, all 8 tones pulse and the slider changes their loudness without clicks.
- [ ] Change the volume during a check. No result is shown.
- [ ] Press Home during a tone. It stops, and the EQ is back on when you return.
- [ ] Start with the volume very low. After the first tone it asks you to turn it up.
- [ ] Finish and tap Save and use. "My hearing" is selected. Close a second check halfway: the EQ sound comes back.

## 14. Quick fixes (0.7.0)
- [ ] With music playing, EQ screen menu → Quick fixes. Tap each one: the change is audible and matches its words. Undo takes back one tap.
- [ ] Tap Done, then Save. The next song in that genre keeps the change.

## 15. Correction strength (0.7.0)
- [ ] With a headphone correction active, move Correction strength on the Headphones screen to 50%. The correction sounds milder, and it stays at 50% after restarting the app.
- [ ] Move an EQ slider afterwards. The correction doesn't jump back to full.

## 16. Song detection (0.7.1)
- [ ] Play a song, force stop EQify, then open it. Home shows the song that is already playing, without skipping.
- [ ] While music plays, let YouTube or Spotify post an alert (a new video, an offer). Home keeps showing the song.
- [ ] Check that each of your music apps is still detected.

## 17. Sleep countdown and watch (0.7.2)
- [ ] Start a 15-minute sleep timer. After two minutes, the notification and the widget show fewer minutes.
- [ ] If you have a Wear OS watch: install the watch app from the same build type as the phone app. Pause, Bass and Sleep each work.
- [ ] Stop EQify on the phone. The watch buttons turn off and it says to open EQify on your phone.

## 18. Compare, listening by day, automatic backup (0.8.0)
- [ ] With music playing, EQ screen menu → Compare presets. Pick one and switch back and forth: the sound changes, and both are about equally loud.
- [ ] "Keep" puts the old sound back. "Use" switches to the other preset.
- [ ] Settings → Safe listening → Listening by day shows today's listening on headphones.
- [ ] Settings → Automatic backup: choose a folder. A file named EQify-auto-backup appears there.

## 19. Indian genres, gentle start, sleep timer (0.9.0)
- [ ] Settings → Detection → Indian music genres on. Play a Bollywood, a Punjabi and a Tamil or Telugu song: Home names a matching genre and the EQ changes.
- [ ] Do the four curves sound right? Say what's too much or too little.
- [ ] Settings → Sound → Gentle start on. Set the volume high, disconnect and reconnect your headphones: it drops to about 50%.
- [ ] Sleep timer: start one, then tap Add 10 min. The time goes up. Try a 2-minute fade.

## 20. Overall tone, favourites on Home, mix (0.10.0)
- [ ] Settings → Sound → Overall tone: Brighter 5 sounds brighter and Warmer 5 warmer, without crackling. The EQ sliders don't move.
- [ ] Set it back to neutral. The sound is the same as before.
- [ ] Star two presets. They appear on Home, and tapping one changes the sound.
- [ ] EQ screen menu → Compare presets → pick one → Mix → Use the mix. The sliders show the halfway sound. Save it.

## 21. Settings search, what's on, fixes (0.11.0)
- [ ] Settings → search → type "treble" → Overall tone. Settings scrolls to it.
- [ ] Turn on bass boost and overall tone, then open Settings → Sound → What's changing your sound. Turn each one off there.
- [ ] On a new install, Home says "No headphones chosen". Connect headphones EQify doesn't know: no correction is used until you pick one.
- [ ] Let a 15-minute sleep timer run out while music plays (0.11.1). The music pauses, and the volume goes back to where it was.
- [ ] Rename one of your presets after moving a slider, then tap Undo. The new name stays.

## 22. What's new, compare correction, preset words (0.12.0)
- [ ] Update over an older version. Home says "EQify was updated". What's new opens a list, and the banner doesn't come back.
- [ ] With a headphone correction in use and music playing: Headphones → Compare with and without. The two sound different but about equally loud. Leave the screen: the correction is back.
- [ ] EQ screen → preset list: the words under each preset make sense.

## 23. Second pair of headphones, extras off (0.13.0)
- [ ] Use a pair with a correction, then connect a different pair EQify doesn't know. Home asks which model it is, and no correction is used. Connect the first pair again: its correction is back.
- [ ] Turn on bass boost and overall tone. In What's changing your sound, tap Turn sound extras off, then Undo.

## 24. Small fixes (0.13.1)
- [ ] Move a slider on one of your presets, then rename it. Save is still there and saves the change under the new name.
- [ ] Settings → scroll to backup → Back up. The message shows at the top of the screen without scrolling.
- [ ] Add the EQify widget: the picker shows a preview (Android 12 and later).

## 25. Presets tile and Duplicate (0.14.0)
- [ ] Star two presets. Add the EQ preset tile in Quick Settings. Each tap changes to the next one, and the sound changes.
- [ ] EQ screen → preset list → three dots on Rock → Duplicate. "Rock (2)" appears under My presets and sounds the same as Rock.
- [ ] Headphones → Compare with and without → Without, then go to your music app. The correction is back on.

## 26. Favourites outside the app, search, sleep length (0.15.0)
- [ ] Star two presets. Long-press EQify's icon: both are listed. Tap one: the sound changes.
- [ ] With "Allow other apps" on, send `com.liteplane.eqify.action.NEXT_PRESET` from Tasker: the next favourite plays.
- [ ] EQ screen → preset list: type "bass". Only matching presets are listed, and the keyboard doesn't hide them.
- [ ] Sleep timer → Another length → pick 20 minutes → Start: the countdown says 20 minutes.

## Found
(Write each problem: the step number, what you did, what happened. Paste this into a new planning chat.)
