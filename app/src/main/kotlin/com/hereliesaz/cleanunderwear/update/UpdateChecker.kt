package com.hereliesaz.cleanunderwear.update

import android.content.Context
import androidx.annotation.StringRes
import com.hereliesaz.aznavrail.updates.AzUpdateChannel
import com.hereliesaz.aznavrail.updates.AzUpdateChecker
import com.hereliesaz.aznavrail.updates.AzUpdateResult
import com.hereliesaz.aznavrail.updates.play.AzPlayUpdates
import com.hereliesaz.cleanunderwear.BuildConfig
import com.hereliesaz.cleanunderwear.R
import com.hereliesaz.cleanunderwear.util.DiagnosticLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton

/** Distribution channel of the installed APK. */
enum class UpdateChannel(@StringRes val labelRes: Int) {
    PLAY(R.string.update_channel_play),
    GITHUB(R.string.update_channel_github),
    OTHER(R.string.update_channel_other)
}

/** The outcome presented by the existing settings and update prompt. */
sealed interface UpdateResult {
    val channel: UpdateChannel

    /** [version] is the GitHub version name or the Play build number. */
    data class Available(override val channel: UpdateChannel, val version: String, val url: String) : UpdateResult
    data class UpToDate(override val channel: UpdateChannel) : UpdateResult
    data class Failed(override val channel: UpdateChannel, val reason: String) : UpdateResult
}

/** Delegates update discovery to AzNavRail; the existing view model owns consent, timing and UI. */
@Singleton
class UpdateChecker @Inject constructor(@ApplicationContext private val context: Context) {
    val currentVersion: String get() = BuildConfig.VERSION_NAME

    fun channel(): UpdateChannel = UpdateChannel.valueOf(AzUpdateChecker.channel(context).name)

    suspend fun check(): UpdateResult = suspendCancellableCoroutine { continuation ->
        AzUpdateChecker.query(context, "HereLiesAz/CleanUnderwear", playSource = AzPlayUpdates) { result ->
            if (result is AzUpdateResult.Failed) DiagnosticLogger.log("Update check failed: ${result.reason}")
            if (continuation.isActive) {
                continuation.resume(mapResult(result, playUrl()) { context.getString(it) })
            }
        }
    }

    /** Store listing; the existing UI falls back to [playWebUrl] when Play is unavailable. */
    fun playUrl() = "market://details?id=${context.packageName}"

    fun playWebUrl() = "https://play.google.com/store/apps/details?id=${context.packageName}"
}

/** Translate shared results without treating a failed or skipped check as up to date. */
internal fun mapResult(result: AzUpdateResult, playUrl: String, message: (Int) -> String): UpdateResult {
    val channel = UpdateChannel.valueOf(result.channel.name)
    return when (result) {
        is AzUpdateResult.Available -> if (channel == UpdateChannel.OTHER) {
            UpdateResult.Failed(channel, message(R.string.update_store_managed))
        } else {
            UpdateResult.Available(channel, result.offer.version, if (channel == UpdateChannel.PLAY) playUrl else result.url)
        }
        is AzUpdateResult.UpToDate -> UpdateResult.UpToDate(channel)
        is AzUpdateResult.Failed -> UpdateResult.Failed(channel, message(when (channel) {
            UpdateChannel.PLAY -> R.string.update_failed_play
            UpdateChannel.GITHUB -> R.string.update_failed_github_unreachable
            UpdateChannel.OTHER -> R.string.update_store_managed
        }))
        is AzUpdateResult.Skipped -> UpdateResult.Failed(channel, message(if (channel == UpdateChannel.OTHER) R.string.update_store_managed else R.string.update_check_unavailable))
    }
}
