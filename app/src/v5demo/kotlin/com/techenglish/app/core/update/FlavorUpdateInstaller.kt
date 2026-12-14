package com.techenglish.app.core.update

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * v5demo ("TechEnglish Lab") is a side-by-side demo build. It must never install
 * the v4 OTA APK (different applicationId) or open a Play Store page that does not exist.
 */
@Singleton
class V5DemoUpdateInstaller @Inject constructor() : FlavorUpdateInstaller {

    override val supportsInAppApkInstall: Boolean = false

    override fun canRequestPackageInstalls(context: Context): Boolean = false

    override fun openInstallSettings(activityContext: Context) = Unit

    override fun installUpdate(activityContext: Context, apkFile: File): Result<Unit> =
        Result.failure(UnsupportedOperationException("Updates are disabled in the v5demo build"))
}

internal object PlatformUpdateInstallerFactory {
    fun create(): FlavorUpdateInstaller = V5DemoUpdateInstaller()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class V5DemoUpdateInstallerModule {
    @Binds
    @Singleton
    abstract fun bindFlavorUpdateInstaller(impl: V5DemoUpdateInstaller): FlavorUpdateInstaller
}
