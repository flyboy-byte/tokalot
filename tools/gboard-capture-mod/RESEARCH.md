# Morphe and Gboard: research notes (2026-12-08)

Verified = read in code or API results today. Inferred = my reasoning, not checked on a device.

## 1. How many Morphe repositories exist
Verified: GitHub search (repositories matching "morphe" in name, description or topics, several
queries merged) returns about 640 distinct repositories, far more than 40. Many are patch bundles
for one or a few apps, plus managers, download helpers and auto-builders. Full list with stars and
last push: `/mnt/project-files/gboard-capture/morphe-repos-all.tsv`. Gboard/keyboard subset (31):
`gboard-related-repos.tsv`. Descriptions are the authors' own text.

Core (MorpheApp org): `morphe-patcher` (the engine), `morphe-patches-template`,
`morphe-patches-library` (shared helpers), `morphe-patches` (official bundle), `morphe-manager`
(Android app, 11k stars), `morphe-desktop`, `morphe-documentation`.

Gboard bundles (verified by reading source): 
- `jasonwu1994/Gboard-patches` (1.4k stars): the largest. Clipboard, web clipboard, FTP server,
  themes, toolbar rows, long-press shortcuts, many flag patches. Single pinned build.
- `jkennethcarino/adobo`: privacy bundle (always-incognito, disable ads/trackers), fingerprints by
  shape, no version pin.
- `JZ6/Flexboard`: swipe gestures, undo-autocorrect, crash reporter. Heavily documented internals
  for 18.0.3 (`docs/*.md`).
- `ShubhamJ010/gboard-clipboard-history`: clipboard history with a ContentProvider API.
- Also: `bjspi/gboard-turbotyper-patches`, `abotmaker/gboard-rambler-enhancements`,
  `Xrishna/Gboard-Ultra-Patches`, `AlexViva0/gboard-patches` (audited fork of jasonwu1994 without
  web clipboard/FTP/QuickJS), `zipzopzippy/gboard-morphe-patch` (limits Gboard's network use).
None of the Gboard bundles I read logs typing. (Verified for the four above; others by description only.)

## 2. How Morphe patching works (verified from `morphe-patcher` docs and template)
1. A **patch bundle** (`.mpp`) is built by Gradle (`./gradlew buildAndroid`) from Kotlin patches
   plus an optional Java **extension** (`.mpe`, compiled to dex and merged into the target app).
2. The **patcher** (`Patcher(PatcherConfig(apkFile))`) decodes the APK (Smali + ARSCLib), runs
   each patch's `execute {}` block, and returns modified dex files and resources.
3. A patch finds code with a **fingerprint**: a partial description of a method (defining class or
   superclass, name, access flags, return type, parameter types, an ordered list of instruction
   filters such as opcodes, string constants, field accesses and method calls). It must match
   exactly one method; obfuscated class names are written as `L` and matched by shape.
4. The patch edits the matched method with smali text (`addInstructions`, `replaceInstruction`,
   `returnEarly`), usually calling into the extension (`invoke-static ... ->foo()V`).
5. Each patch declares `compatibleWith(Compatibility(package, signatures, targets=[AppTarget(version)]))`.
   Morphe Manager uses that to choose the APK to ask for and to warn on a wrong version.
6. The user supplies the original APK; the manager repackages and **re-signs it with its own key**
   and installs it. Gboard checks its own signature at startup, so every Gboard bundle ships a
   "bypass signature" patch, and a "package rename" patch so it installs next to Play Gboard.
   (Flexboard notes that without the bypass the throw lands on a background thread and the
   keyboard still opens, so the bypass is cosmetic on 18.0.3.)

## 3. Which Gboard version to pin
Verified from each repo's source:

| Repo | Gboard target(s) in code |
|---|---|
| jasonwu1994/Gboard-patches | `18.5.4.993608717-release-arm64-v8a` (single; a unit test asserts it; changelog shows bumps 18.0.3 -> 18.5.3 -> 18.5.4) |
| ShubhamJ010/gboard-clipboard-history | 18.4.1, 18.3.1 (release and beta), 18.2.0, 18.1.0, 18.0.3, 18.0.0 |
| JZ6/Flexboard | `18.0.3.954559732-release-arm64-v8a` (single, experimental none) |
| bjspi/gboard-turbotyper-patches | 18.0.3 |
| jkennethcarino/adobo | none declared (signature only) |
Repo descriptions (not code-checked): Xrishna/Gboard-Ultra-Patches and muhib-karim/Rambler-Bangla say 18.5.4.

**Recommendation: pin `18.5.4.993608717-release-arm64-v8a`.** It is the newest build the most active
and most-starred bundle targets, so its signature-bypass and rename patches can be adapted
directly, and the stage-1 hooks do not depend on the build's obfuscated names anyway. Fallback:
`18.0.3.954559732`, the build with the deepest documented internals (Flexboard `docs/`), which is
what stage 2 (key identity, suggestions, undo) would target first. Open points: I did not confirm
APKMirror still hosts 18.5.4 arm64 (inferred yes), and jasonwu1994's changelog lists both 18.5.3
and 18.5.4 with build id 993608717, which looks like a copy slip in their changelog (not verified).
Play will auto-update the real Gboard but not a renamed clone (inferred).

## 4. "Expand what Gboard exposes to Android logging" instead
Inferred, not checked: release Gboard uses R8 and sends analytics to Google's own pipelines rather
than logcat, so there is probably little to switch on in `Log` output. Flexboard's `diagnostic`
patch and its docs are the closest existing example of adding observability. A logging-only route
would need a decompiled APK to confirm; capturing at the IME boundary (this prototype) does not.
