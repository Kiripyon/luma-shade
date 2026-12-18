package com.supershade.ui.shade

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A finished download: what the app said ("Download completed") and the file's name. */
internal data class DownloadDone(val status: String, val fileName: String, val detail: String?)

private val doneRegex = Regex("""(?i)^(download(ed)?\s+(complete|completed|finished)|downloaded)\b""")
private val fileLike = Regex("""\.[A-Za-z0-9]{1,5}$""")

/**
 * Firefox, Chrome and Android's download manager put the file name in the title and
 * "Download complete(d)" (sometimes "• 12 MB") in the text. Only a file-like title matches.
 */
internal fun parseDownloadDone(title: String, text: String): DownloadDone? {
    val t = text.trim()
    val m = doneRegex.find(t) ?: return null
    val name = title.trim()
    if (name.isEmpty() || !fileLike.containsMatchIn(name)) return null
    val detail = t.substring(m.range.last + 1).trim().trimStart('•', '·', '-', ',', ' ').trim().ifEmpty { null }
    return DownloadDone(status = "Download complete", fileName = name, detail = detail)
}

private data class FileKind(val icon: ImageVector, val color: Color)

private fun kindOf(fileName: String): FileKind = when (fileName.substringAfterLast('.', "").lowercase()) {
    "apk", "apks", "xapk" -> FileKind(Icons.Default.Android, Color(0xFF3DDC84))
    "pdf" -> FileKind(Icons.Default.PictureAsPdf, Color(0xFFFF5A5F))
    "jpg", "jpeg", "png", "gif", "webp", "heic" -> FileKind(Icons.Default.Image, Color(0xFF4F8DFF))
    "mp4", "mkv", "webm", "mov" -> FileKind(Icons.Default.VideoFile, Color(0xFFA66BFF))
    "mp3", "m4a", "flac", "wav", "ogg" -> FileKind(Icons.Default.AudioFile, Color(0xFFFF9F43))
    "zip", "rar", "7z", "tar", "gz" -> FileKind(Icons.Default.Archive, Color(0xFFFFC542))
    "doc", "docx", "txt", "odt", "xls", "xlsx", "csv", "ppt", "pptx" -> FileKind(Icons.Default.Description, Color(0xFF2ED4C6))
    else -> FileKind(Icons.Default.InsertDriveFile, Color(0xFF9AA0A6))
}

/**
 * One UI / Glass card for a finished download: a file-type tile with the app's badge,
 * "Download complete" as the title, the full file name (up to two lines) and an Open button.
 */
@Composable
internal fun DownloadDoneRow(
    done: DownloadDone,
    time: String,
    appIcon: ImageBitmap?,
    glass: Boolean,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val kind = kindOf(done.fileName)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(50.dp)) {
            Box(
                Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(kind.color.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(kind.icon, null, tint = kind.color, modifier = Modifier.size(28.dp))
            }
            if (appIcon != null) {
                Image(appIcon, null, Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape))
            }
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    done.status,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                Text(time, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.85f), maxLines = 1)
            }
            Text(
                done.fileName,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp),
                color = scheme.onSurface.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (done.detail != null) {
                Text(done.detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(50),
            color = if (glass) Color.White.copy(alpha = 0.24f) else scheme.onSurface.copy(alpha = 0.12f),
        ) {
            Text(
                "Open",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (glass) Color.White else scheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}
