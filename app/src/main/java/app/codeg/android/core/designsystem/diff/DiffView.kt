package app.codeg.android.core.designsystem.diff

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme

private val AddedFg: Color
    @Composable @ReadOnlyComposable get() = CodegTheme.colors.diffAdded
private val DeletedFg: Color
    @Composable @ReadOnlyComposable get() = CodegTheme.colors.diffDeleted
private val AddedBg = Color(0xFF3DDC84).copy(alpha = 0.12f)
private val DeletedBg = Color(0xFFF55555).copy(alpha = 0.12f)

/**
 * Rows a diff draws before it is asked for more. A `Column`, not a `LazyColumn`, because a
 * diff lives inside the transcript's own list: nesting one lazy list in another is not
 * allowed. The page is what keeps that honest — one tap composes at most [DiffPage.Rows]
 * more rows, so expanding a 5,000-line change is a step at a time rather than a freeze.
 */
object DiffPage {
    const val Rows = 80

    /** How many of [total] rows are drawn once [revealed] extra pages have been asked for. */
    fun visible(total: Int, revealed: Int): Int = (Rows * (revealed + 1)).coerceAtMost(total)

    /** Whether a further tap has anything to add. */
    fun hasMore(total: Int, revealed: Int): Boolean = visible(total, revealed) < total

    /** What a further tap still leaves to reveal, after the page it draws. */
    fun remainingAfterNextPage(total: Int, revealed: Int): Int =
        (total - visible(total, revealed) - Rows).coerceAtLeast(0)
}

/** Renders a parsed unified diff (one or more files). Port of the iOS `DiffView`. */
@Composable
fun DiffView(files: List<DiffFile>, modifier: Modifier = Modifier, collapseAfter: Int = DiffPage.Rows) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (file in files) DiffFileView(file, collapseAfter)
    }
}

@Composable
private fun DiffFileView(file: DiffFile, collapseAfter: Int) {
    val colors = CodegTheme.colors
    val allRows = remember(file) { file.hunks.flatMap { it.rows } }
    val collapsible = allRows.size > collapseAfter
    // Pages revealed beyond the first; 0 is the collapsed state.
    var revealed by remember(file) { mutableIntStateOf(0) }
    val rows = remember(allRows, revealed) { allRows.take(DiffPage.visible(allRows.size, revealed)) }
    val more = DiffPage.hasMore(allRows.size, revealed)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.codeSurface)
            .border(0.5.dp, colors.hairline, RoundedCornerShape(10.dp)),
    ) {
        // Header: mode badge + path + counts.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModeBadge(file.mode)
            Text(
                text = shortPath(file.path),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (file.additions > 0) {
                Text("+${file.additions}", color = AddedFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            if (file.deletions > 0) {
                Text("−${file.deletions}", color = DeletedFg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // Selectable like a code block: copying an added line out of a diff is the common
        // reason to be looking at one, and the transcript's other code is already selectable.
        SelectionContainer {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                Column {
                    for (row in rows) DiffRowView(row)
                }
            }
        }
        if (collapsible) {
            // The label says both halves of it: how much this tap draws, and how much would
            // still be left. "Show 4,920 more lines" for a page of 80 would be a lie.
            val label = if (more) {
                val left = DiffPage.remainingAfterNextPage(allRows.size, revealed)
                if (left > 0) {
                    stringResource(R.string.diff_show_page_more_lines, DiffPage.Rows, left)
                } else {
                    stringResource(R.string.diff_show_more_lines, allRows.size - DiffPage.visible(allRows.size, revealed))
                }
            } else {
                stringResource(R.string.diff_show_less)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { revealed = if (more) revealed + 1 else 0 }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun DiffRowView(row: DiffRow) {
    val colors = CodegTheme.colors
    val (fg, bg, sign) = when (row.kind) {
        DiffRow.Kind.ADDED -> Triple(AddedFg, AddedBg, "+")
        DiffRow.Kind.DELETED -> Triple(DeletedFg, DeletedBg, "−")
        DiffRow.Kind.CONTEXT -> Triple(colors.textSecondary, Color.Transparent, " ")
    }
    Row(
        Modifier.background(bg).padding(vertical = 1.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Gutter(row.oldLine)
        Gutter(row.newLine)
        Text(
            text = sign,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = fg,
            modifier = Modifier.width(14.dp).padding(start = 4.dp),
        )
        Text(
            text = if (row.text.isEmpty()) " " else row.text,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = if (row.kind == DiffRow.Kind.CONTEXT) colors.textPrimary else fg,
            modifier = Modifier.padding(end = 10.dp),
        )
    }
}

@Composable
private fun Gutter(line: Int?) {
    Text(
        text = line?.toString() ?: "",
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        color = CodegTheme.colors.textTertiary,
        modifier = Modifier.width(34.dp).padding(start = 6.dp),
    )
}

@Composable
private fun ModeBadge(mode: DiffFile.Mode) {
    val (label, color) = when (mode) {
        DiffFile.Mode.ADDED -> stringResource(R.string.diff_mode_added) to AddedFg
        DiffFile.Mode.MODIFIED -> stringResource(R.string.diff_mode_modified) to CodegTheme.colors.accent
        DiffFile.Mode.DELETED -> stringResource(R.string.diff_mode_deleted) to DeletedFg
        DiffFile.Mode.RENAMED -> stringResource(R.string.diff_mode_renamed) to CodegTheme.colors.textSecondary
    }
    Text(
        text = label,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

private fun shortPath(path: String): String {
    val parts = path.split("/")
    return if (parts.size <= 3) path else ".../" + parts.takeLast(2).joinToString("/")
}
