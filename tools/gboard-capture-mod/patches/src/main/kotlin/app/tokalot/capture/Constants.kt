package app.tokalot.capture

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val GBOARD_PACKAGE_NAME = "com.google.android.inputmethod.latin"

    /** Gboard's two Google signing-cert digests, as used by the other Gboard bundles (verified in adobo, Flexboard). */
    val GBOARD_SIGNATURES = setOf(
        "7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053",
        "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83",
    )

    val COMPATIBILITY_GBOARD = Compatibility(
        name = "Gboard",
        packageName = GBOARD_PACKAGE_NAME,
        apkFileType = ApkFileType.APK,
        appIconColor = 0x1A73E8,
        signatures = GBOARD_SIGNATURES,
        targets = listOf(
            // Recommended pin (see README). Same build jasonwu1994/Gboard-patches pins.
            AppTarget(version = "18.5.4.993608717-release-arm64-v8a", isExperimental = false),
            // The older build Flexboard and several others pin.
            AppTarget(version = "18.0.3.954559732-release-arm64-v8a", isExperimental = true),
        ),
    )
}
