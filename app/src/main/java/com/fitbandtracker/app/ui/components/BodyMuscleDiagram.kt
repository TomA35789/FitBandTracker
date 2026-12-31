package com.fitbandtracker.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitbandtracker.app.domain.model.MuscleGroup
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError

/**
 * Anatomical Front & Back Body Diagram highlighting primary muscles (Coral/Red)
 * and secondary muscles (Amber/Orange) worked during an exercise or full workout session.
 */
@Composable
fun BodyMuscleDiagramCard(
    title: String,
    primaryMuscles: Set<MuscleGroup>,
    secondaryMuscles: Set<MuscleGroup> = emptySet(),
    modifier: Modifier = Modifier
) {
    val silhouetteColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val inactiveMuscle = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    val primaryColor = CoralError
    val secondaryColor = AmberAccent

    fun colorFor(group: MuscleGroup): Color = when {
        group in primaryMuscles -> primaryColor
        group in secondaryMuscles -> secondaryColor
        else -> inactiveMuscle
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("● Principal", style = MaterialTheme.typography.labelMedium, color = primaryColor)
                    Text("● Secondaire", style = MaterialTheme.typography.labelMedium, color = secondaryColor)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FACE (AVANT)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Canvas(modifier = Modifier.height(210.dp).fillMaxWidth(0.44f)) {
                        drawBodySilhouette(silhouetteColor)
                        drawFrontMuscles(
                            shoulders = colorFor(MuscleGroup.SHOULDERS),
                            chest = colorFor(MuscleGroup.CHEST),
                            biceps = colorFor(MuscleGroup.BICEPS),
                            abs = colorFor(MuscleGroup.ABS),
                            quads = colorFor(MuscleGroup.QUADS)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DOS (ARRIÈRE)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Canvas(modifier = Modifier.height(210.dp).fillMaxWidth(0.8f)) {
                        drawBodySilhouette(silhouetteColor)
                        drawBackMuscles(
                            traps = colorFor(MuscleGroup.TRAPS),
                            shoulders = colorFor(MuscleGroup.SHOULDERS),
                            back = colorFor(MuscleGroup.BACK),
                            triceps = colorFor(MuscleGroup.TRICEPS),
                            glutes = colorFor(MuscleGroup.GLUTES),
                            hamstrings = colorFor(MuscleGroup.HAMSTRINGS),
                            calves = colorFor(MuscleGroup.CALVES)
                        )
                    }
                }
            }

            if (primaryMuscles.isNotEmpty() || secondaryMuscles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    primaryMuscles.forEach { m ->
                        MuscleTagChip(m.displayName, primaryColor)
                    }
                    secondaryMuscles.filter { it !in primaryMuscles }.forEach { m ->
                        MuscleTagChip(m.displayName, secondaryColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleTagChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun DrawScope.drawBodySilhouette(color: Color) {
    val cx = size.width / 2f
    val h = size.height
    val w = (h * 0.48f).coerceAtMost(size.width)

    // Head
    drawCircle(color = color, radius = w * 0.13f, center = Offset(cx, h * 0.09f))
    // Neck
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - w * 0.06f, h * 0.15f),
        size = Size(w * 0.12f, h * 0.05f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Torso
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - w * 0.24f, h * 0.20f),
        size = Size(w * 0.48f, h * 0.34f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    // Left & Right Arms
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - w * 0.41f, h * 0.22f),
        size = Size(w * 0.13f, h * 0.33f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx + w * 0.28f, h * 0.22f),
        size = Size(w * 0.13f, h * 0.33f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Left & Right Legs
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - w * 0.22f, h * 0.54f),
        size = Size(w * 0.18f, h * 0.42f),
        cornerRadius = CornerRadius(16f, 16f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx + w * 0.04f, h * 0.54f),
        size = Size(w * 0.18f, h * 0.42f),
        cornerRadius = CornerRadius(16f, 16f)
    )
}

private fun DrawScope.drawFrontMuscles(
    shoulders: Color,
    chest: Color,
    biceps: Color,
    abs: Color,
    quads: Color
) {
    val cx = size.width / 2f
    val h = size.height
    val w = (h * 0.48f).coerceAtMost(size.width)

    // Shoulders (Deltoids)
    drawOval(shoulders, topLeft = Offset(cx - w * 0.36f, h * 0.20f), size = Size(w * 0.14f, h * 0.09f))
    drawOval(shoulders, topLeft = Offset(cx + w * 0.22f, h * 0.20f), size = Size(w * 0.14f, h * 0.09f))

    // Chest (Pectorals L & R)
    drawRoundRect(chest, topLeft = Offset(cx - w * 0.21f, h * 0.23f), size = Size(w * 0.19f, h * 0.095f), cornerRadius = CornerRadius(10f, 10f))
    drawRoundRect(chest, topLeft = Offset(cx + w * 0.02f, h * 0.23f), size = Size(w * 0.19f, h * 0.095f), cornerRadius = CornerRadius(10f, 10f))

    // Biceps (Upper Arms)
    drawOval(biceps, topLeft = Offset(cx - w * 0.39f, h * 0.29f), size = Size(w * 0.10f, h * 0.12f))
    drawOval(biceps, topLeft = Offset(cx + w * 0.29f, h * 0.29f), size = Size(w * 0.10f, h * 0.12f))

    // Abs (6-pack blocks)
    for (row in 0..2) {
        val y = h * (0.345f + row * 0.055f)
        drawRoundRect(abs, topLeft = Offset(cx - w * 0.12f, y), size = Size(w * 0.105f, h * 0.042f), cornerRadius = CornerRadius(5f, 5f))
        drawRoundRect(abs, topLeft = Offset(cx + w * 0.015f, y), size = Size(w * 0.105f, h * 0.042f), cornerRadius = CornerRadius(5f, 5f))
    }

    // Quads (Front Thighs)
    drawRoundRect(quads, topLeft = Offset(cx - w * 0.20f, h * 0.56f), size = Size(w * 0.14f, h * 0.19f), cornerRadius = CornerRadius(12f, 12f))
    drawRoundRect(quads, topLeft = Offset(cx + w * 0.06f, h * 0.56f), size = Size(w * 0.14f, h * 0.19f), cornerRadius = CornerRadius(12f, 12f))
}

private fun DrawScope.drawBackMuscles(
    traps: Color,
    shoulders: Color,
    back: Color,
    triceps: Color,
    glutes: Color,
    hamstrings: Color,
    calves: Color
) {
    val cx = size.width / 2f
    val h = size.height
    val w = (h * 0.48f).coerceAtMost(size.width)

    // Trapezius (Upper middle back)
    drawOval(traps, topLeft = Offset(cx - w * 0.15f, h * 0.19f), size = Size(w * 0.30f, h * 0.10f))

    // Rear Delts
    drawOval(shoulders, topLeft = Offset(cx - w * 0.36f, h * 0.20f), size = Size(w * 0.13f, h * 0.08f))
    drawOval(shoulders, topLeft = Offset(cx + w * 0.23f, h * 0.20f), size = Size(w * 0.13f, h * 0.08f))

    // Back / Lats
    drawRoundRect(back, topLeft = Offset(cx - w * 0.21f, h * 0.28f), size = Size(w * 0.19f, h * 0.16f), cornerRadius = CornerRadius(10f, 10f))
    drawRoundRect(back, topLeft = Offset(cx + w * 0.02f, h * 0.28f), size = Size(w * 0.19f, h * 0.16f), cornerRadius = CornerRadius(10f, 10f))

    // Triceps
    drawOval(triceps, topLeft = Offset(cx - w * 0.39f, h * 0.29f), size = Size(w * 0.10f, h * 0.12f))
    drawOval(triceps, topLeft = Offset(cx + w * 0.29f, h * 0.29f), size = Size(w * 0.10f, h * 0.12f))

    // Glutes
    drawOval(glutes, topLeft = Offset(cx - w * 0.21f, h * 0.48f), size = Size(w * 0.19f, h * 0.11f))
    drawOval(glutes, topLeft = Offset(cx + w * 0.02f, h * 0.48f), size = Size(w * 0.19f, h * 0.11f))

    // Hamstrings
    drawRoundRect(hamstrings, topLeft = Offset(cx - w * 0.20f, h * 0.60f), size = Size(w * 0.14f, h * 0.16f), cornerRadius = CornerRadius(12f, 12f))
    drawRoundRect(hamstrings, topLeft = Offset(cx + w * 0.06f, h * 0.60f), size = Size(w * 0.14f, h * 0.16f), cornerRadius = CornerRadius(12f, 12f))

    // Calves
    drawOval(calves, topLeft = Offset(cx - w * 0.18f, h * 0.78f), size = Size(w * 0.11f, h * 0.15f))
    drawOval(calves, topLeft = Offset(cx + w * 0.07f, h * 0.78f), size = Size(w * 0.11f, h * 0.15f))
}
