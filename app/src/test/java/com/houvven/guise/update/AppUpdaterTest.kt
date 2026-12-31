package com.houvven.guise.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun installedPackageDeterminesUpdateAndChecksum() {
        val packages = listOf("arm64-v8a", "x86_64", "universal").associateWith {
            "https://github.com/kirifox2525/GuiseX/releases/download/v1/GuiseX-v1-1-$it-release.apk" to it.first().code.toString().padStart(64, '0')
        }
        packages.forEach { (abi, expected) ->
            assertEquals(expected, selectUpdateApk(abi, packages))
            assertThrows(IllegalStateException::class.java) { selectUpdateApk(abi, packages - abi) }
        }
        assertEquals(null, selectUpdateApk("arm64-v8a", null))
        assertThrows(IllegalStateException::class.java) { selectUpdateApk("x86_64", null) }
        assertThrows(IllegalStateException::class.java) {
            selectUpdateApk("universal", mapOf("universal" to packages.getValue("arm64-v8a")))
        }
    }

    @Test
    fun inheritedUpstreamManifestIsRejected() {
        validateUpdateReleaseUrl("https://github.com/kirifox2525/GuiseX/releases")
        validateUpdateReleaseUrl("https://github.com/kirifox2525/GuiseX/releases/tag/v1.0.1")
        assertThrows(IllegalStateException::class.java) {
            validateUpdateReleaseUrl("https://github.com/daxiaamu/Guise_Reborn/releases/tag/v2.1.4")
        }
    }

    @Test
    fun onlyOfficialGuiseXReleaseAssetsAreUsed() {
        val official = "https://github.com/kirifox2525/GuiseX/releases/download/v1.0.1/Guise-1.0.1.apk"
        val upstream = "https://github.com/daxiaamu/Guise_Reborn/releases/download/v2.1.4/Guise-2.1.4.apk"
        assertEquals(listOf(official), guiseXReleaseAssets(listOf(upstream, official, official)))
        assertThrows(IllegalStateException::class.java) {
            guiseXReleaseAssets(listOf(upstream, "https://github.com.example.com/kirifox2525/GuiseX/releases/download/v1.0.1/app.apk"))
        }
    }

    @Test
    fun explicitPrereleaseChannelWorksWithoutVersionSuffix() {
        assertEquals(
            listOf("latest-prerelease.json", "latest-release.json"),
            updateManifestNames("2.1.2", prerelease = true),
        )
        assertEquals(
            listOf("latest-release.json"),
            updateManifestNames("2.1.2", prerelease = false),
        )
    }

    @Test
    fun prereleaseBuildChecksBothChannels() {
        assertEquals(
            listOf("latest-prerelease.json", "latest-release.json"),
            updateManifestNames("2.0.0-beta.4"),
        )
    }

    @Test
    fun releaseBuildChecksOnlyReleaseChannel() {
        assertEquals(
            listOf("latest-release.json"),
            updateManifestNames("2.0.0"),
        )
    }

    @Test
    fun releaseCandidateIsTreatedAsPrerelease() {
        assertEquals(
            listOf("latest-prerelease.json", "latest-release.json"),
            updateManifestNames("2.0.0-rc.1"),
        )
    }

    @Test
    fun stableChannelRejectsPrereleaseManifest() {
        assertThrows(IllegalStateException::class.java) {
            validateUpdateChannel(actualPrerelease = true, expectedPrerelease = false)
        }
    }

    @Test
    fun matchingManifestChannelIsAccepted() {
        validateUpdateChannel(actualPrerelease = false, expectedPrerelease = false)
        validateUpdateChannel(actualPrerelease = true, expectedPrerelease = true)
    }

    @Test
    fun readyDownloadMustBelongToDetectedVersionAndArtifact() {
        val sha = "76b1c1056e149f29547d6bc242d43ec8c8e0c01005e9b43462953f9019d8161c"
        assertTrue(readyArtifactMatches(21, sha, 21, sha.uppercase()))
        assertFalse(readyArtifactMatches(21, sha, 19, sha))
        assertFalse(readyArtifactMatches(21, sha, 21, "old-build"))
        assertFalse(readyArtifactMatches(21, sha, -1, null))
    }
}
