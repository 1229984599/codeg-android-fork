package app.codeg.android.feature.sessiondetail.rendering

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.model.ImageData

/**
 * The picture a message block carries: its base64, or — when the block names a file instead, as a
 * desktop-sent one does — the bytes fetched from the server through [ServerImage].
 */
@Composable
fun InlineImage(image: ImageData, caption: String?, modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    val bitmap = remember(image.data) { decodeBase64Image(image.data) }
    when {
        bitmap != null -> ImageThumbnail(bitmap, caption, modifier)
        image.uri != null -> ServerImage(image.uri, modifier, caption)
        else -> Column(modifier.fillMaxWidth()) {
            Text(
                "[image]",
                fontSize = 12.sp,
                color = colors.textTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.codeSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
    }
}
