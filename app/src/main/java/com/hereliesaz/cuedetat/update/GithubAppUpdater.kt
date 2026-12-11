package com.hereliesaz.cuedetat.update

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.hereliesaz.aznavrail.updates.AzUpdateChecker
import com.hereliesaz.aznavrail.updates.AzUpdateChannel
import com.hereliesaz.aznavrail.updates.AzUpdateResult
import com.hereliesaz.aznavrail.updates.play.AzPlayUpdates
import com.hereliesaz.cuedetat.BuildConfig
import com.hereliesaz.cuedetat.data.GithubRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Routes update notices to the installation source without mixing distribution channels.
 *
 * One signed package ships to both Google Play and GitHub. The package manager identifies
 * Google Play by its installer package. Sideloads, including GitHub APKs, normally report
 * the system package installer or no installer, so they use GitHub Releases.
 *
 * Play installs use the Play In-App Updates availability API to check the release visible
 * to that account/track, but the user chooses to install through the Play Store app.
 * GitHub installs compare GitHub release tags and open the APK/release in the browser.
 *
 * This app never installs packages directly and needs no REQUEST_INSTALL_PACKAGES permission.
 */
@Singleton
class GithubAppUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val githubRepository: GithubRepository,
) : AppUpdater {

    override val isSupported: Boolean = true

    override suspend fun checkForUpdate(): UpdateInfo? = suspendCancellableCoroutine { continuation ->
        AzUpdateChecker.query(
            context, "HereLiesAz/CueDetat", playSource = AzPlayUpdates,
            allowDebug = BuildConfig.DEBUG, includePrereleases = BuildConfig.DEBUG,
        ) { result ->
            if (!continuation.isActive) return@query
            val info = if (result is AzUpdateResult.Available) when (result.channel) {
                AzUpdateChannel.PLAY -> result.offer.version.substringAfterLast(' ').toIntOrNull()
                    ?.takeIf { it > BuildConfig.VERSION_CODE }
                    ?.let { UpdateInfo(it.toString(), null, null, UpdateSource.GOOGLE_PLAY) }
                AzUpdateChannel.GITHUB -> UpdateInfo(
                    result.offer.version, result.asset?.downloadUrl?.takeIf(::isGithubUrl),
                    result.url.takeIf(::isGithubUrl), UpdateSource.GITHUB,
                )
                AzUpdateChannel.OTHER -> null
            } else null
            continuation.resume(info)
        }
    }

    /** Source-checked route: never offer a GitHub APK to a Play-installed copy. */
    override suspend fun downloadAndInstall(activity: Activity, info: UpdateInfo) {
        if (info.source != installationSource()) {
            Log.w(TAG, "Refusing update from a different install source: ${info.source}")
            return
        }
        when (info.source) {
            UpdateSource.GOOGLE_PLAY -> openGooglePlay(activity)
            UpdateSource.GITHUB -> {
                val url = info.apkUrl?.takeIf(::isGithubUrl)
                    ?: info.releaseUrl?.takeIf(::isGithubUrl)
                    ?: return
                runCatching {
                    activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure { Log.e(TAG, "No app to open $url", it) }
            }
        }
    }

    private fun openGooglePlay(activity: Activity) {
        val marketUri = Uri.parse("market://details?id=${context.packageName}")
        try {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, marketUri).setPackage(PLAY_STORE)
            )
        } catch (e: ActivityNotFoundException) {
            openPlayWebFallback(activity)
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to open Play Store app", e)
            openPlayWebFallback(activity)
        }
    }

    private fun openPlayWebFallback(activity: Activity) {
        val url = "https://play.google.com/store/apps/details?id=${context.packageName}"
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { Log.e(TAG, "No app to open Google Play listing", it) }
    }

    /** True for an https URL whose host is in [GITHUB_HOSTS] (no userinfo tricks). */
    private fun isGithubUrl(url: String): Boolean {
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.rawUserInfo == null &&
            uri.host?.lowercase() in GITHUB_HOSTS
    }

    private fun installationSource(): UpdateSource? = when (AzUpdateChecker.channel(context)) {
        AzUpdateChannel.PLAY -> UpdateSource.GOOGLE_PLAY
        AzUpdateChannel.GITHUB -> UpdateSource.GITHUB
        AzUpdateChannel.OTHER -> null
    }

    private companion object {
        const val TAG = "GithubAppUpdater"

        /** Hosts a release page or release-asset download may live on. */
        val GITHUB_HOSTS = setOf("github.com", "objects.githubusercontent.com")
        const val PLAY_STORE = "com.android.vending"
    }
}
