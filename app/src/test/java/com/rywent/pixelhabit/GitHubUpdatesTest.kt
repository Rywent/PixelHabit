package com.rywent.pixelhabit

import com.rywent.pixelhabit.updates.GitHubRelease
import com.rywent.pixelhabit.updates.ReleaseAsset
import com.rywent.pixelhabit.updates.ReleaseVersion
import com.rywent.pixelhabit.updates.UpdateException
import com.rywent.pixelhabit.updates.newerApk
import org.junit.Assert.*
import org.junit.Test

class GitHubUpdatesTest {
    private val current = checkNotNull(ReleaseVersion.parse("0.1.2"))
    private val release = GitHubRelease(
        tag = "v0.1.3",
        assets = listOf(
            ReleaseAsset(
                name = "PixelHabit-v0.1.3.apk",
                url = "https://github.com/Rywent/PixelHabit/releases/download/v0.1.3/PixelHabit-v0.1.3.apk",
                size = 1024
            )
        )
    )

    @Test
    fun versionsCompareNumericallyAndIgnorePrereleaseTags() {
        val next = checkNotNull(ReleaseVersion.parse("v0.1.10"))
        assertTrue(next > checkNotNull(ReleaseVersion.parse("0.1.9")))
        assertNull(ReleaseVersion.parse("v0.1.3-beta"))
    }

    @Test
    fun offersOnlyAStableUpgradeFromTheExpectedReleasePath() {
        assertEquals("0.1.3", release.newerApk(current)?.version.toString())
        assertNull(release.newerApk(checkNotNull(ReleaseVersion.parse("0.1.3"))))
        assertNull(release.copy(draft = true).newerApk(current))
        assertNull(release.copy(prerelease = true).newerApk(current))
        val wrongRepo = release.assets.single().copy(url = release.assets.single().url.replace("Rywent", "other"))
        assertThrows(UpdateException::class.java) {
            release.copy(assets = listOf(wrongRepo)).newerApk(current)
        }
    }

    @Test
    fun aReleaseWithoutItsApkDoesNotOfferAnInstall() {
        assertThrows(UpdateException::class.java) {
            release.copy(assets = emptyList()).newerApk(current)
        }
    }
}
