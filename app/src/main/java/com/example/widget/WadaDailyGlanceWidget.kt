package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R

/**
 * Offline Jetpack Glance Home Screen Widget displaying today's deterministic
 * Sanzo Wada Daily Style Inspiration swatches and palette number.
 * Tapping anywhere on the widget launches straight into Outfit Canvas.
 */
class WadaDailyGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WadaWidgetSnapshotStore.read(context)
        provideContent {
            GlanceTheme {
                DailyPaletteWidgetContent(context = context, snapshot = snapshot)
            }
        }
    }

    companion object {
        suspend fun requestUpdate(context: Context) {
            runCatching {
                WadaDailyGlanceWidget().updateAll(context.applicationContext)
            }
        }

        fun buildOpenOutfitIntent(context: Context): Intent {
            return Intent(context.applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(
                    WadaWidgetSnapshotStore.EXTRA_WIDGET_DESTINATION,
                    WadaWidgetSnapshotStore.DEST_OUTFIT_CANVAS
                )
            }
        }
    }
}

@Composable
private fun DailyPaletteWidgetContent(
    context: Context,
    snapshot: WadaWidgetSnapshot
) {
    val openOutfitAction = actionStartActivity(
        WadaDailyGlanceWidget.buildOpenOutfitIntent(context)
    )
    val paletteLabel = if (snapshot.paletteId > 10_000) {
        context.getString(R.string.widget_custom_palette_badge, snapshot.paletteId - 10_000)
    } else {
        context.getString(R.string.widget_palette_badge, snapshot.paletteId)
    }
    val subtitle = if (snapshot.hasClosetInspiration) {
        context.getString(R.string.widget_subtitle_closet_ready)
    } else {
        context.getString(R.string.widget_subtitle_tap_to_style)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(openOutfitAction)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.widget_daily_header),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = paletteLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        Text(
            text = snapshot.paletteName,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            snapshot.colors.take(4).forEachIndexed { index, hex ->
                if (index > 0) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                }
                val color = parseHexSafe(hex)
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(34.dp)
                        .cornerRadius(12.dp)
                        .background(ColorProvider(color))
                ) {}
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Text(
            text = subtitle,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }
}

private fun parseHexSafe(hex: String): Color {
    return try {
        val formatted = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(formatted))
    } catch (_: Exception) {
        Color(0xFF1D2A44)
    }
}
