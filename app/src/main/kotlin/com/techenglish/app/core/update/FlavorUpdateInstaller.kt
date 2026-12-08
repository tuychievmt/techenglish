package com.techenglish.app.core.update

import android.content.Context
import java.io.File

/**
 * Flavor-specific update installer abstraction (D-03, D-04):
 * - `standalone` installs verified APKs via FileProvider.
 * - `pad` opens Google Play Store listing and never sideloads APKs.
 */
interface FlavorUpdateInstaller {
    val supportsInAppApkInstall: Boolean
    fun canRequestPackageInstalls(context: Context): Boolean
    fun openInstallSettings(activityContext: Context)
    fun installUpdate(activityContext: Context, apkFile: File): Result<Unit>
}
