package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DownloadStatus
import com.example.core.DownloadTask
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AngkorBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = AngkorTheme.colors
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(c.bgPrimary, c.bgSecondary, c.bgPrimary)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.primaryGlow.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.neonAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.55f),
                        radius = size.width * 0.65f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    glowingBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = AngkorTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (glowingBorder) {
        Brush.linearGradient(listOf(c.neonAccent.copy(alpha = 0.75f), c.primaryGlow.copy(alpha = 0.35f)))
    } else {
        Brush.linearGradient(listOf(c.borderSubtle, Color.White.copy(alpha = 0.06f)))
    }

    Surface(
        modifier = modifier
            .then(
                if (glowingBorder) Modifier.shadow(12.dp, shape, ambientColor = c.neonAccent, spotColor = c.primaryGlow)
                else Modifier
            )
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = c.glassSurface,
        border = BorderStroke(if (glowingBorder) 1.2.dp else 1.dp, borderBrush)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun NeonPlayButton(
    text: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(60.dp)
            .shadow(
                elevation = if (enabled) 18.dp else 2.dp,
                shape = shape,
                ambientColor = c.neonAccent,
                spotColor = c.primaryGlow
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    if (enabled) listOf(c.primaryGlow, c.neonAccent)
                    else listOf(Color(0xFF1F2A3E), Color(0xFF28354D))
                )
            )
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.35f else 0.1f), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = 2.sp
                ),
                color = if (enabled) Color(0xFF020914) else TextSecondary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 10.sp
                    ),
                    color = if (enabled) Color(0xFF04172D) else c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AngkorBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val c = AngkorTheme.colors
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(if (compact) 34.dp else 42.dp)
                .clip(RoundedCornerShape(11.dp))
                .border(1.dp, c.neonAccent.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.angkor_icon_fg),
                contentDescription = "Angkor Client logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "ANGKOR CLIENT",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RajdhaniFont,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    fontSize = if (compact) 17.sp else 20.sp
                ),
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = "POWERED BY PHEAP_KHMER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFont,
                    fontSize = if (compact) 8.5.sp else 9.5.sp,
                    letterSpacing = 0.8.sp
                ),
                color = c.neonAccent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(CircleShape)
                        .background(c.neonAccent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.2.sp),
                    color = TextPrimary
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 11.dp, top = 2.dp)
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun DownloadTaskRow(
    task: DownloadTask,
    onCancel: () -> Unit,
    formatBytes: (Long) -> String
) {
    val c = AngkorTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = task.progress,
        animationSpec = spring(),
        label = "dl_progress"
    )
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when (task.status) {
                    DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.CloudDownload
                },
                contentDescription = null,
                tint = when (task.status) {
                    DownloadStatus.COMPLETED -> c.success
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> c.danger
                    else -> c.neonAccent
                },
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (task.status) {
                        DownloadStatus.FAILED -> task.errorMessage ?: "Download failed"
                        DownloadStatus.VERIFYING -> "Verifying SHA-1 integrity…"
                        DownloadStatus.COMPLETED -> "Completed • ${formatBytes(task.totalBytes)}"
                        DownloadStatus.CANCELLED -> "Cancelled"
                        else -> "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)} • ${formatBytes(task.speedBytesPerSec)}/s"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (task.status == DownloadStatus.FAILED) c.danger else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.VERIFYING) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = c.neonAccent,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(c.primaryGlow.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

fun formatCompactCount(value: Long): String = when {
    value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
    value >= 1_000L -> "%.1fK".format(value / 1_000.0)
    else -> value.toString()
}
