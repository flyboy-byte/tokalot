package app.tokalot.capture

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.tokalot.capture.Constants.COMPATIBILITY_GBOARD

private const val CAPTURE = "Lapp/tokalot/capture/extension/TypingCapture;"
private const val IME = "Landroid/inputmethodservice/InputMethodService;"

/**
 * Stage 1 typing capture. UNBUILT AND UNTESTED: written against the Morphe APIs as used by
 * Flexboard/adobo and the Morphe template, with no Android toolchain available to compile it.
 *
 * Each hook is a single static call inserted at index 0 that passes only parameter registers
 * (p0 = this), so no scratch register is touched and no liveness analysis is needed.
 */
@Suppress("unused")
val typingCapturePatch = bytecodePatch(
    name = "Typing capture (local)",
    description = "Logs masked typing statistics (touch positions, word length and shape, " +
        "kept/changed outcome, deletes) to the app's private storage. Skips password, email, " +
        "URL, number, name and address fields and incognito fields. Nothing leaves the phone.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_GBOARD)
    extendWith("extensions/extension.mpe")

    execute {
        OnStartInputViewFingerprint.method.addInstructions(
            0,
            "invoke-static { p0, p1, p2 }, $CAPTURE->onStartInputView($IME" +
                "Landroid/view/inputmethod/EditorInfo;Z)V",
        )
        OnFinishInputFingerprint.method.addInstructions(
            0,
            "invoke-static { p0 }, $CAPTURE->onFinishInput($IME)V",
        )
        OnUpdateSelectionFingerprint.method.addInstructions(
            0,
            "invoke-static/range { p0 .. p6 }, $CAPTURE->onUpdateSelection($IME" + "IIIIII)V",
        )
    }
}
