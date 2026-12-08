package com.techenglish.app.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PadUpdateInstaller @Inject constructor() : FlavorUpdateInstaller {

    override val supportsInAppApkInstall: Boolean = false

    override fun canRequestPackageInstalls(context: Context): Boolean = false

    override fun openInstallSettings(activityContext: Context) = Unit

    override fun installUpdate(activityContext: Context, apkFile: File): Result<Unit> {
        val pkg = activityContext.packageName
        return runCatching {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val startedMarket = runCatching {
                activityContext.startActivity(marketIntent)
            }.isSuccess
            if (!startedMarket) {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                activityContext.startActivity(webIntent)
            }
        }
    }
}

internal object PlatformUpdateInstallerFactory {
    fun create(): FlavorUpdateInstaller = PadUpdateInstaller()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PadUpdateInstallerModule {
    @Binds
    @Singleton
    abstract fun bindFlavorUpdateInstaller(impl: PadUpdateInstaller): FlavorUpdateInstaller
}
