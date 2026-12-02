package com.myschedule.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.myschedule.app.MainActivity
import com.myschedule.app.domain.displayIcon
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

// ---------------------------------------------------------------- общие детали

@Composable
private fun rootModifier(ctx: Context, snap: WidgetSnapshot): GlanceModifier {
    val size = LocalSize.current
    val bmp = remember(size, snap.tokens, snap.opacity) {
        WidgetBackground.create(ctx, size.width.value, size.height.value, snap.tokens, snap.opacity)
    }
    return GlanceModifier
        .fillMaxSize()
        .background(ImageProvider(bmp))
        .clickable(actionStartActivity<MainActivity>())
}

private fun st(color: ColorProvider, size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size.sp, fontWeight = weight)

@Composable
private fun IconTile(emoji: String, size: Dp, p: WP) {
    Box(
        modifier = GlanceModifier.size(size).background(p.panel).cornerRadius(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = TextStyle(color = p.text, fontSize = (size.value * 0.55f).sp))
    }
}

@Composable
private fun RoomPill(room: String, p: WP) {
    Text(
        "каб. $room", maxLines = 1, style = st(p.text, 10, FontWeight.Medium),
        modifier = GlanceModifier.background(p.panel).cornerRadius(8.dp).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** Шесть точек Пн–Сб: сегодняшний день выделен. */
@Composable
private fun DaysDots(snap: WidgetSnapshot, p: WP) {
    val today = snap.now.dayOfWeek.value - 1
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..5) {
            val isToday = i == today
            Text("●", style = TextStyle(color = if (isToday) p.accent else p.muted, fontSize = if (isToday) 9.sp else 7.sp))
            Spacer(GlanceModifier.width(3.dp))
        }
    }
}

@Composable
private fun UpcomingRow(l: com.myschedule.app.data.Lesson, p: WP, nameSize: Int = 12, infoSize: Int = 10) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(l.displayIcon(), style = TextStyle(color = p.text, fontSize = (nameSize + 2).sp))
        Spacer(GlanceModifier.width(6.dp))
        Column {
            Text(l.subject, maxLines = 1, style = st(p.text, nameSize, FontWeight.Bold))
            Text(
                listOfNotNull(fmtTime(l.startMinutes), l.room.takeIf { it.isNotBlank() }?.let { "каб. $it" }).joinToString(" · "),
                maxLines = 1, style = st(p.muted, infoSize),
            )
        }
    }
}

// ---------------------------------------------------------------- малый (2×2)

@Composable
fun SmallContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WP(snap.tokens)
    val m = snap.toModel()
    Column(modifier = rootModifier(ctx, snap).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(m.icon, style = TextStyle(color = p.text, fontSize = 16.sp))
            Spacer(GlanceModifier.width(6.dp))
            Text(m.label.uppercase(), maxLines = 1, style = st(p.muted, 9, FontWeight.Medium))
        }
        Spacer(GlanceModifier.height(3.dp))
        Text(m.title, maxLines = 2, style = st(p.text, 15, FontWeight.Bold))
        Spacer(GlanceModifier.defaultWeight())
        if (m.timerSeconds != null) {
            AndroidRemoteViews(TimerViews.build(ctx, m.timerSeconds, p.textInt, 24f))
        } else {
            m.timeRange?.let { Text(it, maxLines = 1, style = st(p.text, 17, FontWeight.Bold)) }
        }
        Text(m.smallNext, maxLines = 1, style = st(p.muted, 11))
    }
}

// ---------------------------------------------------------------- средний (4×2)

@Composable
fun MediumContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WP(snap.tokens)
    val m = snap.toModel()
    val size = LocalSize.current
    val showPanel = size.width >= 230.dp && m.upcoming.isNotEmpty()
    val rows = if (size.height < 120.dp) 2 else 3

    Row(modifier = rootModifier(ctx, snap).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            Text(m.label.uppercase(), maxLines = 1, style = st(p.muted, 10, FontWeight.Medium))
            Spacer(GlanceModifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(m.icon, 30.dp, p)
                Spacer(GlanceModifier.width(8.dp))
                Column {
                    Text(m.title, maxLines = 1, style = st(p.text, 15, FontWeight.Bold))
                    m.room?.let { RoomPill(it, p) }
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            if (m.timerSeconds != null) {
                AndroidRemoteViews(TimerViews.build(ctx, m.timerSeconds, p.textInt, 30f))
                m.timerCaption?.let { Text(it, maxLines = 1, style = st(p.muted, 10)) }
                m.progress?.let {
                    if (size.height >= 110.dp) {
                        Spacer(GlanceModifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = it, modifier = GlanceModifier.fillMaxWidth(),
                            color = p.accent, backgroundColor = p.track,
                        )
                    }
                }
            } else {
                m.timeRange?.let { Text(it, maxLines = 1, style = st(p.text, 24, FontWeight.Bold)) }
                m.dayLabel?.let { Text(it, maxLines = 1, style = st(p.accent, 13, FontWeight.Bold)) }
            }
            if (size.height >= 130.dp) {
                Spacer(GlanceModifier.height(6.dp))
                DaysDots(snap, p)
            }
        }
        if (showPanel) {
            Spacer(GlanceModifier.width(10.dp))
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().background(p.panel).cornerRadius(16.dp).padding(10.dp),
            ) {
                Text("ДАЛЬШЕ", maxLines = 1, style = st(p.muted, 9, FontWeight.Medium))
                m.upcoming.take(rows).forEach { (l, _) ->
                    Spacer(GlanceModifier.height(5.dp))
                    UpcomingRow(l, p)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- большой (4×4)

@Composable
fun LargeContent(ctx: Context, snap: WidgetSnapshot) {
    val p = WP(snap.tokens)
    val m = snap.toModel()
    val size = LocalSize.current
    val maxRows = ((size.height.value - 300f) / 30f).toInt().coerceIn(0, 6)
    val rest = m.upcoming.take(maxRows)

    Column(modifier = rootModifier(ctx, snap).padding(16.dp)) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(snap.dayName, maxLines = 1, style = st(p.text, 18, FontWeight.Bold))
                Text(snap.dateText, maxLines = 1, style = st(p.muted, 11))
            }
            Text(m.label.uppercase(), maxLines = 1, style = st(p.muted, 10, FontWeight.Medium))
        }
        Spacer(GlanceModifier.height(10.dp))

        Column(modifier = GlanceModifier.fillMaxWidth().background(p.panel).cornerRadius(18.dp).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(m.icon, 44.dp, p)
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(m.title, maxLines = 2, style = st(p.text, 20, FontWeight.Bold))
                    Text(
                        listOfNotNull(m.timeRange, m.room?.let { "каб. $it" }).joinToString(" · "),
                        maxLines = 1, style = st(p.muted, 12),
                    )
                }
            }
            if (m.timerSeconds != null) {
                Spacer(GlanceModifier.height(8.dp))
                AndroidRemoteViews(TimerViews.build(ctx, m.timerSeconds, p.textInt, 38f))
                m.timerCaption?.let { Text(it, maxLines = 1, style = st(p.muted, 11)) }
                m.progress?.let {
                    Spacer(GlanceModifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = it, modifier = GlanceModifier.fillMaxWidth(),
                        color = p.accent, backgroundColor = p.track,
                    )
                }
            } else {
                m.dayLabel?.let {
                    Spacer(GlanceModifier.height(6.dp))
                    Text(it, maxLines = 1, style = st(p.accent, 16, FontWeight.Bold))
                }
            }
        }

        if (rest.isNotEmpty()) {
            Spacer(GlanceModifier.height(12.dp))
            Text("ДАЛЬШЕ", maxLines = 1, style = st(p.muted, 9, FontWeight.Medium))
            rest.forEach { (l, _) ->
                Spacer(GlanceModifier.height(6.dp))
                UpcomingRow(l, p, nameSize = 13, infoSize = 11)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        DaysDots(snap, p)
    }
}
