package ucb.playswap.feature.game.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi
import playswap.shared.generated.resources.Res
import ucb.playswap.feature.game.domain.repository.GameImageRepository

private val SUPPORTED_EXTENSIONS = listOf("jpg", "jpeg", "png", "webp")

@OptIn(ExperimentalResourceApi::class)
class LocalGameImageRepository(
    private val readFileBytes: suspend (String) -> ByteArray = { path -> Res.readBytes(path) }
) : GameImageRepository {

    private val mutex = Mutex()
    private val cache = HashMap<String, ByteArray?>()

    override suspend fun resolveImageBytes(pictureKey: String?, title: String?): ByteArray? {
        val cleanKey = pictureKey?.trim()?.takeIf { it.isNotEmpty() }
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanKey == null && cleanTitle == null) return null

        val cacheKey = "${cleanKey.orEmpty()}|${cleanTitle.orEmpty()}"
        mutex.withLock {
            if (cache.containsKey(cacheKey)) return cache[cacheKey]
        }

        val bytes = loadFromGameCovers(cleanKey, cleanTitle)
        mutex.withLock {
            cache[cacheKey] = bytes
        }
        return bytes
    }

    private suspend fun loadFromGameCovers(pictureKey: String?, title: String?): ByteArray? {
        for (path in candidatePaths(pictureKey, title)) {
            try {
                return readFileBytes(path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Try next candidate path
            }
        }
        return null
    }

    internal fun candidatePaths(pictureKey: String?, title: String?): List<String> {
        val paths = LinkedHashSet<String>()

        fun addBase(base: String) {
            val clean = base.removePrefix("/").substringAfterLast('/')
            if (clean.isEmpty()) return
            val hasSupportedExt = SUPPORTED_EXTENSIONS.any { ext ->
                clean.endsWith(".$ext", ignoreCase = true)
            }
            if (hasSupportedExt) {
                paths.add("files/GameCovers/$clean")
            } else {
                SUPPORTED_EXTENSIONS.forEach { ext ->
                    paths.add("files/GameCovers/$clean.$ext")
                }
            }
        }

        if (!pictureKey.isNullOrBlank()) {
            val filePart = pictureKey.removePrefix("/").substringAfterLast('/')
            addBase(filePart)
            val withoutExt = stripSupportedExtension(filePart)
            addBase(slugify(withoutExt, '-'))
            addBase(slugify(withoutExt, '_'))
        }

        if (!title.isNullOrBlank()) {
            val titleSlug = slugify(title, '-')
            addBase(titleSlug)
            addBase(slugify(title, '_'))
            // Also try common shortened title prefixes (e.g. "zelda-breath-of-the-wild", "spider-man-miles-morales")
            for (prefix in listOf("the-legend-of-", "marvels-", "marvel-s-")) {
                if (titleSlug.startsWith(prefix)) {
                    addBase(titleSlug.removePrefix(prefix))
                }
            }
        }

        return paths.toList()
    }

    private fun stripSupportedExtension(name: String): String {
        val ext = SUPPORTED_EXTENSIONS.firstOrNull { name.endsWith(".$it", ignoreCase = true) }
        return if (ext != null) name.dropLast(ext.length + 1) else name
    }

    private fun slugify(input: String, separator: Char): String {
        val sb = StringBuilder(input.length)
        var lastWasSep = true
        for (rawChar in input.lowercase()) {
            val ch = when (rawChar) {
                'á', 'à', 'ä', 'â' -> 'a'
                'é', 'è', 'ë', 'ê' -> 'e'
                'í', 'ì', 'ï', 'î' -> 'i'
                'ó', 'ò', 'ö', 'ô' -> 'o'
                'ú', 'ù', 'ü', 'û' -> 'u'
                'ñ' -> 'n'
                else -> rawChar
            }
            if (ch in 'a'..'z' || ch in '0'..'9') {
                sb.append(ch)
                lastWasSep = false
            } else if (ch == '\'' || ch == '’') {
                // Skip apostrophes inside words like "Demon's" -> "demons", "Marvel's" -> "marvels"
            } else if (!lastWasSep) {
                sb.append(separator)
                lastWasSep = true
            }
        }
        return sb.toString().trim(separator)
    }
}
