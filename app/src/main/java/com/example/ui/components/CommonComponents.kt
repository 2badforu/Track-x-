package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AssetCategory
import com.example.data.model.AssetCondition
import com.example.data.model.AssetStatus
import com.example.data.model.CheckOutcome
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent

fun categoryIcon(category: AssetCategory): ImageVector = when (category) {
    AssetCategory.GADGET -> Icons.Rounded.Devices
    AssetCategory.HOME_GOOD -> Icons.Rounded.Chair
    AssetCategory.WORK_TOOL -> Icons.Rounded.Build
    AssetCategory.VEHICLE_GEAR -> Icons.Rounded.DirectionsCar
    AssetCategory.COLLECTIBLE -> Icons.Rounded.Diamond
    AssetCategory.ACCESSORY -> Icons.Rounded.Headphones
    AssetCategory.OTHER -> Icons.Rounded.Category
}

fun categoryColor(category: AssetCategory): Color = when (category) {
    AssetCategory.GADGET -> EmeraldVibrant
    AssetCategory.HOME_GOOD -> SkyInfo
    AssetCategory.WORK_TOOL -> AmberWarning
    AssetCategory.VEHICLE_GEAR -> TealAccent
    AssetCategory.COLLECTIBLE -> VioletAccent
    AssetCategory.ACCESSORY -> RoseAccent
    AssetCategory.OTHER -> SlateMuted
}

@Composable
fun conditionColor(condition: AssetCondition): Color = when (condition) {
    AssetCondition.MINT -> EmeraldVibrant
    AssetCondition.GOOD -> TealAccent
    AssetCondition.FAIR -> AmberWarning
    AssetCondition.POOR -> CrimsonError
    AssetCondition.DAMAGED -> CrimsonError
}

@Composable
fun statusColor(status: AssetStatus): Color = when (status) {
    AssetStatus.ACTIVE -> EmeraldVibrant
    AssetStatus.IN_REPAIR -> AmberWarning
    AssetStatus.LENT_OUT -> SkyInfo
    AssetStatus.MISSING -> CrimsonError
    AssetStatus.SOLD -> SlateMuted
    AssetStatus.ARCHIVED -> SlateMuted
}

@Composable
fun outcomeColor(outcome: CheckOutcome): Color = when (outcome) {
    CheckOutcome.OK -> EmeraldVibrant
    CheckOutcome.ISSUE -> AmberWarning
    CheckOutcome.MISSING -> CrimsonError
}

@Composable
fun AssetAvatar(
    category: AssetCategory,
    photoUri: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val tint = categoryColor(category)
    if (photoUri.isNotBlank()) {
        AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.cd_asset_photo),
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .background(tint.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.label,
                tint = tint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

@Composable
fun PillTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MonoValueText(
    text: String,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = style.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = fontWeight
        ),
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun ProgressRing(
    progress: Float,
    ringColor: Color,
    trackColor: Color,
    size: Dp = 74.dp,
    strokeWidth: Dp = 7.dp,
    centerTitle: String,
    centerSubtitle: String,
    titleColor: Color = Color.White,
    subtitleColor: Color = Color.White.copy(alpha = 0.72f)
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "progress_ring"
    )
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = stroke
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = titleColor
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onActionClick != null) {
            androidx.compose.material3.TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun InlineStatusDot(color: Color, size: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(color, CircleShape)
    )
}
