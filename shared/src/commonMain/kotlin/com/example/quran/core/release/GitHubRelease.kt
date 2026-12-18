package com.example.quran.core.release

import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path

private const val REPOSITORY = "jav-ed/tatmain"
const val RELEASE_PAGE = "github.com/$REPOSITORY/releases"
/** The page of one published version, without the scheme, as the app's links are written. */
fun releasePage(version: String) = "$RELEASE_PAGE/tag/v$version"
const val ISSUES_PAGE = "github.com/$REPOSITORY/issues"
const val REPORT_BUG = "$ISSUES_PAGE/new?template=bug.md"
const val SUGGEST_CHANGE = "$ISSUES_PAGE/new?template=suggestion.md"
private const val LATEST = "https://api.github.com/repos/$REPOSITORY/releases/latest"
private val releaseJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class PublishedRelease(@SerialName("tag_name") val tag: String, val draft: Boolean, val prerelease: Boolean)

/** Only the version number crosses into the UI. No links or copy from a remote release are rendered. */
internal fun publishedVersion(body: String): String {
    val release = releaseJson.decodeFromString<PublishedRelease>(body)
    require(!release.draft && !release.prerelease) { "GitHub latest returned an unpublished or preview release: ${release.tag}" }
    require(release.tag.startsWith("v")) { "Expected GitHub tag vMAJOR.MINOR.PATCH, found ${release.tag}" }
    return release.tag.drop(1).also { versionCode(it) }
}

internal fun versionCode(version: String): Int {
    val parts = version.split('.')
    require(parts.size == 3 && parts.all { it.matches(Regex("0|[1-9][0-9]?")) }) {
        "Expected three version numbers from 0 to 99, got '$version'"
    }
    val (major, minor, patch) = parts.map(String::toInt)
    return major * 10000 + minor * 100 + patch
}

/** Use the app's gated transport. A failed transfer cannot interrupt reading or supply a version. */
internal suspend fun latestRelease(fetcher: FileFetcher, cache: Path): String? = withContext(Dispatchers.IO) {
    val files = FileSystem.SYSTEM
    files.createDirectories(cache)
    val target = cache / "latest-release.json"
    files.delete(target, mustExist = false)
    try {
        fetcher.fetch(FetchRequest(LATEST, target, 32_768, allowRedirects = false, sizeIsHint = true))
        publishedVersion(files.read(target) { readUtf8() })
    } catch (hold: WifiRequired) {
        null
    } catch (failure: DownloadFailure) {
        println("GitHub update check did not complete: ${failure.message}")
        null
    } finally {
        files.delete(target, mustExist = false)
    }
}
