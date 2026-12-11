package com.hereliesaz.cleanunderwear.update

import com.hereliesaz.aznavrail.updates.AzUpdateChannel
import com.hereliesaz.aznavrail.updates.AzUpdateOffer
import com.hereliesaz.aznavrail.updates.AzUpdateResult
import com.hereliesaz.cleanunderwear.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** The shared module tests version ordering and release parsing; these tests cover the UI adapter. */
class UpdateCheckerTest {
    private val playUrl = "market://details?id=com.hereliesaz.cleanunderwear"
    private fun map(result: AzUpdateResult) = mapResult(result, playUrl) { it.toString() }

    @Test fun githubOfferPreservesExactVersionAndUrl() {
        val url = "https://github.com/HereLiesAz/CleanUnderwear/releases/tag/1.10.4"
        assertEquals(UpdateResult.Available(UpdateChannel.GITHUB, "1.10.4.2", url),
            map(AzUpdateResult.Available(AzUpdateChannel.GITHUB, AzUpdateOffer("1.10.4.2"), url)))
    }

    @Test fun playOfferUsesInstalledPackageListing() {
        assertEquals(UpdateResult.Available(UpdateChannel.PLAY, "build 123", playUrl),
            map(AzUpdateResult.Available(AzUpdateChannel.PLAY, AzUpdateOffer("build 123"), "https://play.google.com/store/apps/details?id=com.hereliesaz.cleanunderwear")))
    }

    @Test fun failedAndSkippedChecksAreNotUpToDate() {
        assertEquals(UpdateResult.Failed(UpdateChannel.GITHUB, R.string.update_failed_github_unreachable.toString()),
            map(AzUpdateResult.Failed(AzUpdateChannel.GITHUB, "offline")))
        assertEquals(UpdateResult.Failed(UpdateChannel.OTHER, R.string.update_store_managed.toString()),
            map(AzUpdateResult.Skipped(AzUpdateChannel.OTHER)))
        assertEquals(UpdateResult.UpToDate(UpdateChannel.PLAY), map(AzUpdateResult.UpToDate(AzUpdateChannel.PLAY)))
    }
}
