package com.nexora.booster

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(23.dp))
            .background(CardColor)
            .border(
                1.dp,
                Color.White.copy(alpha = 0.05f),
                RoundedCornerShape(23.dp)
            )
            .padding(17.dp),
        content = content
    )
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White
    )
}

@Composable
fun StatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(19.dp))
            .background(CardColor)
            .padding(vertical = 17.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = Muted,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(7.dp))

        Text(
            value,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            maxLines = 1
        )
    }
}

@Composable
fun BoostRing(
    palette: NexoraPalette,
    animate: Boolean,
    onClick: () -> Unit
) {
    val rotation = if (animate) {
        val transition = rememberInfiniteTransition(
            label = "boost"
        )

        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 6500,
                    easing = LinearEasing
                )
            ),
            label = "rotation"
        )

        angle
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(248.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.23f),
                            Color.Transparent
                        )
                    )
                )
        )

        Canvas(
            modifier = Modifier
                .size(200.dp)
                .rotate(rotation)
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                style = Stroke(width = 3.dp.toPx())
            )

            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        palette.primary,
                        palette.secondary,
                        palette.primary
                    )
                ),
                startAngle = 0f,
                sweepAngle = 285f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx())
            )

            drawArc(
                color = palette.secondary,
                startAngle = 305f,
                sweepAngle = 32f,
                useCenter = false,
                style = Stroke(width = 5.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(174.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.24f),
                            CardColor
                        )
                    )
                )
                .border(
                    1.dp,
                    palette.primary.copy(alpha = 0.55f),
                    CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Bolt,
                    contentDescription = "Подготовка к игре",
                    tint = palette.secondary,
                    modifier = Modifier.size(54.dp)
                )

                Text(
                    "BOOST",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 25.sp,
                    letterSpacing = 3.sp
                )

                Text(
                    "ПРОВЕРКА",
                    color = Muted,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
fun GameIcon(game: Game) {
    val context = LocalContext.current

    val bitmap by produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = game.pkg
    ) {
        value = withContext(Dispatchers.IO) {
            GameRepository.icon(context, game.pkg)
        }
    }

    val image = bitmap

    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = game.name,
            modifier = Modifier
                .size(49.dp)
                .clip(RoundedCornerShape(13.dp))
        )
    } else {
        Icon(
            Icons.Default.SportsEsports,
            contentDescription = null,
            tint = Muted,
            modifier = Modifier.size(49.dp)
        )
    }
}

@Composable
fun GameRow(
    game: Game,
    palette: NexoraPalette,
    selected: Boolean,
    launches: Int,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
    onRemove: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected)
                    palette.primary.copy(alpha = 0.15f)
                else CardColor
            )
            .border(
                width = 1.dp,
                color = if (selected)
                    palette.primary.copy(alpha = 0.65f)
                else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onSelect)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GameIcon(game)

        Spacer(Modifier.width(13.dp))

        Column(Modifier.weight(1f)) {
            Text(
                game.name,
                fontSize = 16.sp,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                "Запусков: $launches",
                fontSize = 12.sp,
                color = Muted
            )
        }

        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Убрать из библиотеки",
                    tint = Muted
                )
            }
        }

        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .size(43.dp)
                .background(
                    palette.primary.copy(alpha = 0.18f),
                    CircleShape
                )
        ) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "Запустить",
                tint = palette.primary
            )
        }
    }
}

@Composable
fun InfoRow(
    name: String,
    value: String,
    color: Color = Color.White
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            name,
            color = Muted,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )

        Text(
            value,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
