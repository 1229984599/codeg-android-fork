package app.codeg.android.feature.sessiondetail.rendering

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The most of one picture this client will pull: the server's own local-image budget. */
private const val MAX_IMAGE_BYTES = 8L * 1024 * 1024

/** A long turn can name many pictures; hold this much decoded at a time, newest first. */
private const val IMAGE_CACHE_BYTES = 32L * 1024 * 1024

/** Two days of pasted images, swept on the next copy. */
private const val CLIP_TTL_MS = 48L * 60 * 60 * 1000

/**
 * Where the transcript's pictures come from: a path a message named, resolved and read as base64
 * through the two server reads, decoded, and held for as long as the screen is.
 *
 * The phone has no path to the server's filesystem — the desktop reads a screenshot off its own
 * disk, this device cannot — so the bytes travel: [readAbsolute] for a path anywhere on the server
 * (`/tmp/qr.png`, where an agent usually puts one) and [readInRoot] for one inside the session's
 * workspace, which the server confines and canonicalizes itself.
 */
@Stable
class ServerImageLoader(
    private val root: () -> String?,
    private val readAbsolute: suspend (path: String, maxBytes: Long) -> String?,
    private val readInRoot: suspend (rootPath: String, path: String, maxBytes: Long) -> String?,
) {
    private val cache = object : LinkedHashMap<String, ImageBitmap>(16, 0.75f, /* accessOrder = */ true) {}
    private var cachedBytes = 0L

    /** Main-thread confined, like the rest of the UI: a load starts on the composition that needs
     *  it, so two rows asking for the same picture share one fetch instead of racing. */
    private val loading = HashMap<String, CompletableDeferred<ImageBitmap?>>()

    /** The decoded picture [source] names, or null when it is not one this client can draw. */
    suspend fun load(source: String): ImageBitmap? {
        val target = resolveImageTarget(source, root()) ?: return null
        cache[target.key]?.let { return it }
        loading[target.key]?.let { return it.await() }

        val pending = CompletableDeferred<ImageBitmap?>()
        loading[target.key] = pending
        var bitmap: ImageBitmap? = null
        try {
            val base64 = if (target.absolute) {
                readAbsolute(target.path, MAX_IMAGE_BYTES)
            } else {
                readInRoot(target.root, target.path, MAX_IMAGE_BYTES)
            }
            bitmap = base64?.let { withContext(Dispatchers.Default) { decodeBase64Image(it) } }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
        } finally {
            loading.remove(target.key)
            if (!pending.isCompleted) pending.complete(bitmap)
        }
        bitmap?.let { remember(target.key, it) }
        return bitmap
    }

    private fun remember(key: String, bitmap: ImageBitmap) {
        cache[key] = bitmap
        cachedBytes += sizeOf(bitmap)
        if (cache.size == 1) return
        val entries = cache.entries.iterator()
        while (cachedBytes > IMAGE_CACHE_BYTES && entries.hasNext()) {
            val entry = entries.next()
            // The picture just asked for is worth keeping even if it alone blows the budget.
            if (entry.key == key) continue
            entries.remove()
            cachedBytes -= sizeOf(entry.value)
        }
    }

    private fun sizeOf(bitmap: ImageBitmap): Long = bitmap.width.toLong() * bitmap.height * 4L
}

/** The loader the transcript draws its server-side pictures with; null where there is none. */
val LocalServerImages = compositionLocalOf<ServerImageLoader?> { null }

/** Where one source string points: [path] as it is sent, and which read it goes to. */
internal data class ImageTarget(val key: String, val path: String, val absolute: Boolean, val root: String) {
    companion object {
        /** The same key for the same file, however it was spelled. */
        fun relative(root: String, path: String) = ImageTarget("$root/$path", path, absolute = false, root = root)
        fun absolute(path: String) = ImageTarget(path, path, absolute = true, root = "")
    }
}

/** Extensions `BitmapFactory` can decode. SVG is deliberately absent: this device has no decoder
 *  for it, and a silently missing picture is worse than a line naming the file it was. */
private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "avif")

/** A URL scheme other than `file:` — and, unlike `C:\`, a real scheme rather than a drive. */
private val URI_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
private val DRIVE_PATH = Regex("^[a-zA-Z]:[\\\\/]")
private val ABSOLUTE_PATH = Regex("^[a-zA-Z]:/")

/**
 * The file a Markdown destination or an image block's `uri` names, or null when this client has no
 * way to read it: another scheme (`http`, `data`, `content`), a relative path with no workspace to
 * resolve against, or an extension that is not an image.
 *
 * An absolute path goes to the server unconfined, which is the point: an agent's screenshot is
 * usually in `/tmp`, outside every workspace, and that is exactly the picture the desktop shows
 * and a phone cannot.
 */
internal fun resolveImageTarget(source: String, root: String?): ImageTarget? {
    val raw = source.trim()
    if (raw.isEmpty()) return null
    val path = when {
        raw.startsWith("file:", ignoreCase = true) -> {
            // Hand-split rather than `Uri.parse`: the authority marker is the only difference
            // between `file:///tmp/a.png`, `file://host/a.png` (a share) and `file://C:/a.png`
            // (a drive), and this stays testable without the platform.
            val body = raw.substring(5)
            when {
                body.startsWith("///") -> body.substring(2)
                body.startsWith("//") && DRIVE_PATH.containsMatchIn(body.substring(2)) -> body.substring(2)
                body.startsWith("//") -> body
                body.startsWith("/") -> body
                DRIVE_PATH.containsMatchIn(body) -> body
                body.isEmpty() -> return null
                else -> "/$body"
            }
        }
        // A drive letter is a path, not a scheme (the same rule the desktop applies).
        URI_SCHEME.containsMatchIn(raw) && !DRIVE_PATH.containsMatchIn(raw) -> return null
        else -> raw.substringBefore('?').substringBefore('#')
    }
    if (path.isEmpty() || path.any { it.code < 0x20 || it.code == 0x7f }) return null
    val normalized = path.replace('\\', '/').removePrefix("./")
    if (normalized.substringAfterLast('.', "").lowercase() !in IMAGE_EXTENSIONS) return null
    if (normalized.startsWith("/") || ABSOLUTE_PATH.containsMatchIn(normalized)) {
        return ImageTarget.absolute(normalized)
    }
    val workspace = root?.takeIf { it.isNotBlank() } ?: return null
    return ImageTarget.relative(workspace, normalized)
}

/** The bytes behind a base64 answer. A `data:` prefix is tolerated: some servers send one. */
internal fun decodeBase64Image(base64: String): ImageBitmap? = runCatching {
    val payload = base64.substringAfter("base64,", base64)
    val bytes = Base64.decode(payload, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

/** What [ServerImage] has for a source so far. */
private sealed interface ServerImageState {
    data object Loading : ServerImageState
    data object Failed : ServerImageState
    data class Ready(val bitmap: ImageBitmap) : ServerImageState
}

/**
 * A picture that lives on the server, named the way the message named it: fetched as base64 through
 * [LocalServerImages], decoded, and drawn as the same thumbnail an inline image gets — tap for the
 * full-screen viewer, which saves it to the gallery or puts it on the clipboard.
 *
 * Nothing is drawn where there is no loader (a preview, another screen) or the source is not a file
 * this client can read; a source that *looked* like one but did not load says so with its path.
 */
@Composable
fun ServerImage(source: String, modifier: Modifier = Modifier, caption: String? = null) {
    val loader = LocalServerImages.current ?: return
    val colors = CodegTheme.colors
    var state by remember(source) { mutableStateOf<ServerImageState>(ServerImageState.Loading) }
    LaunchedEffect(source, loader) {
        state = loader.load(source)?.let { ServerImageState.Ready(it) } ?: ServerImageState.Failed
    }
    when (val current = state) {
        ServerImageState.Loading -> Box(
            modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.codeSurface),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        }
        ServerImageState.Failed -> Text(
            stringResource(R.string.image_viewer_unavailable, source),
            fontSize = 12.sp,
            color = colors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.codeSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
        is ServerImageState.Ready -> ImageThumbnail(current.bitmap, caption, modifier)
    }
}

/**
 * The transcript's thumbnail of a decoded picture: capped in height, rounded, and the tap that
 * opens it full-screen. Shared by inline base64 images and the ones fetched from the server, so a
 * screenshot looks the same however it reached the phone.
 */
@Composable
internal fun ImageThumbnail(bitmap: ImageBitmap, caption: String?, modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    var viewer by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Image(
            bitmap = bitmap,
            contentDescription = caption,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { viewer = true },
        )
        if (!caption.isNullOrBlank()) {
            Text(
                caption,
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = colors.textTertiary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    if (viewer) ImageViewerDialog(bitmap = bitmap, onDismiss = { viewer = false })
}

/**
 * Put [bitmap] on the clipboard as an image: written to this app's shared cache and handed over as
 * a content URI, which is how a chat app pastes it. The share folder is the one the app's provider
 * already exposes (`res/xml/render_file_paths.xml`).
 */
internal fun copyImageToClipboard(context: Context, bitmap: ImageBitmap): Boolean = runCatching {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - CLIP_TTL_MS
    dir.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.deleteRecursively() }
    val file = File(dir, "clip-${System.currentTimeMillis()}.png")
    file.outputStream().use { out ->
        bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.renderfiles", file)
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
    clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "Codeg image", uri))
    true
}.getOrDefault(false)
