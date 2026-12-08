package com.techenglish.app.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StandaloneUpdateInstaller @Inject constructor() : FlavorUpdateInstaller {

    override val supportsInAppApkInstall: Boolean = true

    override fun canRequestPackageInstalls(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    override fun openInstallSettings(activityContext: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activityContext.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                activityContext.startActivity(settingsIntent)
            }
        }
    }

    override fun installUpdate(activityContext: Context, apkFile: File): Result<Unit> {
        return runCatching {
            val appCtx = activityContext.applicationContext
            val apkUri = FileProvider.getUriForFile(
                appCtx,
                "${appCtx.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, AppUpdateGateManager.APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(installIntent)
        }
    }
}

internal object PlatformUpdateInstallerFactory {
    fun create(): FlavorUpdateInstaller = StandaloneUpdateInstaller()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StandaloneUpdateInstallerModule {
    @Binds
    @Singleton
    abstract fun bindFlavorUpdateInstaller(impl: StandaloneUpdateInstaller): FlavorUpdateInstaller
}
