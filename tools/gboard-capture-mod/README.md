# Gboard typing-capture mod (prototype, stage 1)

A Morphe patch bundle that logs how you type on a patched copy of Gboard, for the keyboard
improvement pipeline in `docs/proposals/keyboard-improvement-pipeline.md` (Route 4). It is meant
for your own phone, or someone else's phone **only if they have agreed and know it is running**.

**Status: not built, not run on a phone.** No Android SDK, no Gboard APK and no access to Morphe's
Maven registry in the environment this was written in. What *was* run: the privacy rules and the
log writer (30 plain-Java checks, `check/GuardCheck.java`), and `TypingCapture.java` was compiled
against hand-written Android stubs (not the real SDK). The Kotlin patch is unchecked.

## Layout (same shape as `MorpheApp/morphe-patches-template`)

    extensions/extension/src/main/java/app/tokalot/capture/extension/
        CaptureGuard.java   privacy rules: which fields are skipped, word masking (pure Java)
        CaptureLog.java     JSONL writer, one file per day, 7-day auto-delete, wipe()
        TypingCapture.java  entry points called from patched Gboard; touch tap via Window.Callback
    patches/src/main/kotlin/app/tokalot/capture/
        Constants.kt        Gboard compatibility (package, signing digests, target versions)
        Fingerprints.kt     three fingerprints on framework-named IME methods
        TypingCapturePatch.kt   the patch: three static calls inserted at method entry
    check/GuardCheck.java   plain-JVM checks

To build: clone the Morphe patches template, drop these two source trees in, set `group`/`about`
in `patches/build.gradle.kts`, run `./gradlew buildAndroid`, then patch your Gboard APK with Morphe
Manager or Morphe Desktop. You will also need a signature bypass and an "install as clone"
(package rename) patch; Flexboard and jasonwu1994 both have working ones to adapt (all GPL-3.0).

## How it hooks Gboard, and why this avoids version fragility

Most Gboard patches fingerprint obfuscated classes (`Lftq;`, `Lfsf;` in Flexboard), which break
on every new build. This patch instead hooks three methods that **override public Android
framework methods of `InputMethodService`**; R8 cannot rename those:

| Hook | Used for |
|---|---|
| `onStartInputView(EditorInfo, boolean)` | Decide per field whether capture is allowed; install the touch tap |
| `onFinishInput()` | Stop capturing |
| `onUpdateSelection(6 ints)` | Cursor and composing-region changes: compose, commit, delete, jump |

Each hook is one `invoke-static` at index 0 using only parameter registers (p0 = this), so no
scratch-register analysis is needed (Flexboard's bigger patches need that, see its
`validateScratchRegisters`). Touches are seen by wrapping the keyboard window's `Window.Callback`
with a pass-through proxy; no Gboard key class is touched.

## What is logged (stage 1)

`field` (app package, only for allowed fields), `skipped_field` (no details), `touch`
(action, x, y, time), `compose` (word length, case shape like `Aaaa`), `commit` (typed vs final
length and shape, outcome `kept` / `changed`), `delete`, `cursor_jump`. Real words are **not**
stored (`CAPTURE_TEXT = false`); the word being composed lives in memory only until committed.

Skipped entirely: password, visible password, web password, email, web email, email subject,
URL, person name, postal address, every number/phone/date field, and any field whose app sets the
no-personalized-learning flag (Gboard's own incognito signal). Files are in the app's private
folder (`files/capture/cap-YYYYMMDD.jsonl`), deleted after 7 days.

## Not in stage 1 (needs a pinned build and a decompiled APK)

- Which key was hit (touch x/y is logged, mapping to a key needs the layout) and gesture type.
- The suggestion strip contents and which suggestion was tapped.
- An explicit "undo autocorrect" event. Flexboard shows Gboard has internal key code -10076
  (`REVERT_AUTO_CORRECTION`) on 18.0.3, but it sits in obfuscated `LatinIme->q`; stage 1 can only
  infer a revert from a `changed` commit followed by a retype.
- A settings screen with export, wipe button and an on-screen "capture is on" indicator.
- Assumption to confirm on a real APK: Gboard's IME class itself overrides all three methods.
