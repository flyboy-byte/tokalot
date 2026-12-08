package app.tokalot.capture

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

private const val INPUT_METHOD_SERVICE = "Landroid/inputmethodservice/InputMethodService;"

/**
 * These three methods override public framework methods of InputMethodService, so their names and
 * parameter types are NOT obfuscated by R8 and do not change between Gboard builds. That is the
 * whole point of this design: no obfuscated Gboard class letters are needed for stage 1.
 *
 * Assumption (inferred, not yet checked against a real APK): Gboard's IME class declares all
 * three overrides. If one is missing the fingerprint fails and patching stops with a clear error,
 * rather than silently capturing less.
 */
internal object OnStartInputViewFingerprint : Fingerprint(
    superclass = INPUT_METHOD_SERVICE,
    name = "onStartInputView",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("Landroid/view/inputmethod/EditorInfo;", "Z"),
)

internal object OnFinishInputFingerprint : Fingerprint(
    superclass = INPUT_METHOD_SERVICE,
    name = "onFinishInput",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf(),
)

internal object OnUpdateSelectionFingerprint : Fingerprint(
    superclass = INPUT_METHOD_SERVICE,
    name = "onUpdateSelection",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "V",
    parameters = listOf("I", "I", "I", "I", "I", "I"),
)
