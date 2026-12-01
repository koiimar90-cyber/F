
package com.myschedule.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import com.myschedule.app.MainActivity
import com.myschedule.app.domain.fmtTime

// ---------------------------------------------------------------- виджеты

class SmallScheduleWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshot.load(context)
        provideContent { SmallContent(context, snap) }
    }
}

class MediumScheduleWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshot.load(context)
        provideContent { MediumContent(context, snap) }
    }
}

class LargeScheduleWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetSnapshot.load(context)
        provideContent { LargeContent(context, snap) }
    }
}

class SmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallScheduleWidget()
}

class MediumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumScheduleWidget()
}

class LargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeScheduleWidget()
}

// ---------------------------------------------------------------- общее

private fun root(p: WidgetPalette): GlanceModifier =
    GlanceModifier
        .fillMaxSize()
        .background(p.background)
        .cornerRadius(24.dp)
        .clickable(actionStartActivity<MainActivity>())

private fun style(
    color: ColorProvider,
    size: Int,
    weight: FontWeight = FontWeight.Normal
) = TextStyle(
    color = color,
    fontSize = size.sp,
    fontWeight = weight
)

// ---------------------------------------------------------------- малый (2×2)

@Composable
fun SmallContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WidgetPalette(snap.dark)
    val m = snap.toModel()

    Column(modifier = root(p).padding(12.dp)) {
        Text(
            m.label.uppercase(),
            maxLines = 1,
            style = style(p.secondary, 10, FontWeight.Medium)
        )

        Spacer(GlanceModifier.height(2.dp))

        Text(
            m.title,
            maxLines = 2,
            style = style(p.primary, 15, FontWeight.Bold)
        )

        Spacer(GlanceModifier.defaultWeight())

        if (m.timerSeconds != null) {
            AndroidRemoteViews(
                TimerViews.build(ctx, m.timerSeconds, p.primaryInt, 24f)
            )
        }

        m.smallNext?.let {
            Text(it, maxLines = 1, style = style(p.secondary, 11))
        }
    }
}

// ---------------------------------------------------------------- средний (4×2)

@Composable
fun MediumContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WidgetPalette(snap.dark)
    val m = snap.toModel()
    val accent = ColorProvider(m.accent ?: p.primaryRaw)
    val compact = LocalSize.current.height < 100.dp

    Column(modifier = root(p).padding(14.dp)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                snap.dayName.uppercase(),
                maxLines = 1,
                style = style(p.secondary, 10, FontWeight.Medium)
            )

            Spacer(GlanceModifier.defaultWeight())

            Text(
                m.label,
                maxLines = 1,
                style = style(p.secondary, 11, FontWeight.Medium)
            )
        }

        Spacer(GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    m.title,
                    maxLines = 1,
                    style = style(p.primary, 19, FontWeight.Bold)
                )

                m.detail?.let {
                    Text(it, maxLines = 1, style = style(p.secondary, 11))
                }
            }

            if (m.timerSeconds != null) {
                Column(horizontalAlignment = Alignment.End) {
                    AndroidRemoteViews(
                        TimerViews.build(ctx, m.timerSeconds, p.primaryInt, 28f)
                    )

                    m.timerCaption?.let {
                        Text(it, maxLines = 1, style = style(p.secondary, 10))
                    }
                }
            }
        }

        Spacer(GlanceModifier.defaultWeight())

        m.progress?.let {
            LinearProgressIndicator(
                progress = it,
                modifier = GlanceModifier.fillMaxWidth(),
                color = accent,
                backgroundColor = p.track
            )
        }

        if (!compact) {
            Spacer(GlanceModifier.height(6.dp))

            Text(
                m.nextLine,
                maxLines = 1,
                style = style(p.primary, 12, FontWeight.Medium)
            )
        }
    }
}

// ---------------------------------------------------------------- большой (4×4)

@Composable
fun LargeContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WidgetPalette(snap.dark)
    val m = snap.toModel()
    val accent = ColorProvider(m.accent ?: p.primaryRaw)
    val nowSec = snap.nowSeconds

    // Сколько строк остальных уроков влезает по высоте.
    val maxRows = ((LocalSize.current.height.value - 330f) / 24f)
        .toInt()
        .coerceIn(0, 7)

    val rest = snap.lessons.withIndex()
        .filter { (_, l) ->
            l.startMinutes * 60 > nowSec && l.id != m.next?.id
        }
        .take(maxRows)

    Column(modifier = root(p).padding(16.dp)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    snap.dayName,
                    maxLines = 1,
                    style = style(p.primary, 18, FontWeight.Bold)
                )

                Text(
                    snap.dateText,
                    maxLines = 1,
                    style = style(p.secondary, 11)
                )
            }

            Text(
                m.label,
                maxLines = 1,
                style = style(p.secondary, 12, FontWeight.Medium)
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(p.card)
                .cornerRadius(18.dp)
                .padding(14.dp)
        ) {
            Text(
                m.title,
                maxLines = 2,
                style = style(p.primary, 22, FontWeight.Bold)
            )

            m.detail?.let {
                Text(it, maxLines = 1, style = style(p.secondary, 12))
            }

            if (m.timerSeconds != null) {
                Spacer(GlanceModifier.height(6.dp))

                AndroidRemoteViews(
                    TimerViews.build(ctx, m.timerSeconds, p.primaryInt, 38f)
                )

                m.timerCaption?.let {
                    Text(it, maxLines = 1, style = style(p.secondary, 11))
                }
            }

            m.progress?.let {
                Spacer(GlanceModifier.height(10.dp))

                LinearProgressIndicator(
                    progress = it,
                    modifier = GlanceModifier.fillMaxWidth(),
                    color = accent,
                    backgroundColor = p.track
                )
            }
        }

        m.next?.let { next ->
            Spacer(GlanceModifier.height(8.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(p.card)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        "СЛЕДУЮЩИЙ УРОК",
                        maxLines = 1,
                        style = style(p.secondary, 9, FontWeight.Medium)
                    )

                    Text(
                        next.subject,
                        maxLines = 1,
                        style = style(p.primary, 14, FontWeight.Bold)
                    )
                }

                Text(
                    "${fmtTime(next.startMinutes)}–${fmtTime(next.endMinutes)}",
                    maxLines = 1,
                    style = style(p.primary, 12, FontWeight.Medium)
                )
            }
        }

        if (rest.isNotEmpty()) {
            Spacer(GlanceModifier.height(10.dp))

            Text(
                "ПОЗЖЕ СЕГОДНЯ",
                maxLines = 1,
                style = style(p.secondary, 9, FontWeight.Medium)
            )

            Spacer(GlanceModifier.height(4.dp))

            rest.forEach { (index, l) ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${index + 1}",
                        maxLines = 1,
                        style = style(p.secondary, 12)
                    )

                    Spacer(GlanceModifier.width(10.dp))

                    Text(
                        l.subject,
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                        style = style(p.primary, 13)
                    )

                    Text(
                        fmtTime(l.startMinutes),
                        maxLines = 1,
                        style = style(p.secondary, 12)
                    )
                }
            }
        }
    }
}
