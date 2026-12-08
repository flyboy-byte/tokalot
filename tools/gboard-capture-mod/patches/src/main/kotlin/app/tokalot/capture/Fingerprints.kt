package app.tokalot.capture

import app.morphe.patcher.Fingerprint


/**
 * These three methods carry public Android framework names (R8 keeps names that override framework
 * methods). Verified: jasonwu1994's 18.5.4 targets declare `onStartInputView(EditorInfo,Z)V`,
 * `onUpdateSelection(IIIIII)V` and `onStartInput` by those names on one class (`Lphr;`).
 * Not verified: that this class is the InputMethodService subclass itself, so the extension
 * takes `Object` and checks `instanceof` instead of trusting the type. That is the
 * whole point of this design: no obfuscated Gboard class letters are needed for stage 1.
 *
 * Assumption (inferred, not yet checked against a real APK): Gboard's IME class declares all
 * three overrides. If one is missing the fingerprint fails and patching stops with a clear error,
 * rather than silently capturing less.
 */
internal object OnUpdateSelectionFingerprint : Fingerprint(
    name = "onUpdateSelection",
    returnType = "V",
    parameters = listOf("I", "I", "I", "I", "I", "I"),
)

internal object OnStartInputViewFingerprint : Fingerprint(
    classFingerprint = OnUpdateSelectionFingerprint,
    name = "onStartInputView",
    returnType = "V",
    parameters = listOf("Landroid/view/inputmethod/EditorInfo;", "Z"),
)

internal object OnFinishInputFingerprint : Fingerprint(
    classFingerprint = OnUpdateSelectionFingerprint,
    name = "onFinishInput",
    returnType = "V",
    parameters = listOf(),
)

