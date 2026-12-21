package com.hiago.desempenho.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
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
import com.hiago.desempenho.DesempenhoApp
import com.hiago.desempenho.MainActivity
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.Logic
import java.time.LocalDate

/** O que o widget mostra: o placar de hoje, a régua da semana e o próximo item que falta. */
data class PlacarData(val done: Int, val total: Int, val week: List<Pair<String, Float>>, val next: String?) {
    companion object {
        private val letters = listOf("S", "T", "Q", "Q", "S", "S", "D")

        suspend fun load(context: Context): PlacarData {
            val dao = (context.applicationContext as DesempenhoApp).db.dao()
            val today = LocalDate.now().toEpochDay()
            val items = dao.allItemsOnce().filter { !it.archived }
            // 7 dias da régua e mais a semana antes, para saber se a meta semanal já tinha sido batida
            val entries = dao.entriesSince(today - 13).groupBy { it.itemId }.mapValues { (_, l) -> l.associateBy { it.day } }
            fun due(day: Long): List<Item> = items.filter { it.createdDay <= day && Logic.isDue(it, entries[it.id].orEmpty(), day) }
            fun handled(i: Item, day: Long) = Logic.isHandled(i, entries[i.id]?.get(day))
            val todayDue = due(today)
            val week = (6 downTo 0).map { k ->
                val d = today - k
                val list = due(d)
                val p = if (list.isEmpty()) 0f else list.count { handled(it, d) }.toFloat() / list.size
                letters[LocalDate.ofEpochDay(d).dayOfWeek.value - 1] to p
            }
            val next = todayDue.filter { !handled(it, today) }
                .sortedWith(compareBy({ it.dayPeriod.ordinal }, { it.position }))
                .firstOrNull()?.name
            return PlacarData(todayDue.count { handled(it, today) }, todayDue.size, week, next)
        }
    }
}

private val Bg = Color(0xFF19191B)
private val Text1 = Color(0xFFEDEDED)
private val Text2 = Color(0xFFA1A1A6)
private val Muted = Color(0xFF8B8B91)
private val Track = Color(0xFF2A2A2D)
private val Jade = Color(0xFF5EC4A6)

/** Widget "Placar do dia" (Desempenho). Grande: placar, segmentos e próxima; pequeno: placar e régua. */
class PlacarWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(140.dp, 140.dp), DpSize(250.dp, 140.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = runCatching { PlacarData.load(context) }.getOrNull()
        provideContent { Content(data) }
    }

    companion object {
        suspend fun refresh(context: Context) = runCatching { PlacarWidget().updateAll(context) }
    }
}

@Composable
private fun Content(d: PlacarData?) {
    val wide = LocalSize.current.width >= 250.dp
    Column(
        GlanceModifier
            .fillMaxSize()
            .background(Bg)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        if (d == null) {
            Text("Desempenho", style = TextStyle(color = ColorProvider(Text2), fontSize = 13.sp))
            return@Column
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = GlanceModifier.fillMaxWidth()) {
            Text("${d.done}", style = TextStyle(color = ColorProvider(Text1), fontSize = 40.sp, fontWeight = FontWeight.Medium))
            Spacer(GlanceModifier.width(6.dp))
            Text(
                if (d.total > 0 && d.done == d.total) "de ${d.total}, completo" else "de ${d.total} hoje",
                style = TextStyle(color = ColorProvider(if (d.total > 0 && d.done == d.total) Jade else Text2), fontSize = 15.sp),
                modifier = GlanceModifier.padding(bottom = 6.dp),
            )
        }
        Spacer(GlanceModifier.height(12.dp))
        if (wide) {
            Segments(d.done, d.total)
            Spacer(GlanceModifier.height(14.dp))
            Text(if (d.next == null) "Nada faltando" else "Próximo", style = TextStyle(color = ColorProvider(Text2), fontSize = 12.sp))
            d.next?.let {
                Text(it, maxLines = 1, style = TextStyle(color = ColorProvider(Text1), fontSize = 15.sp, fontWeight = FontWeight.Medium))
            }
        } else {
            Ruler(d.week)
        }
    }
}

@Composable
private fun Segments(done: Int, total: Int) {
    val n = total.coerceIn(1, 12)
    val filled = if (total == 0) 0 else Math.round(done.toFloat() / total * n)
    Row(GlanceModifier.fillMaxWidth().height(6.dp)) {
        for (i in 0 until n) {
            Box(GlanceModifier.defaultWeight().height(6.dp).cornerRadius(3.dp).background(if (i < filled) Jade else Track)) {}
            if (i < n - 1) Spacer(GlanceModifier.width(3.dp))
        }
    }
}

@Composable
private fun Ruler(week: List<Pair<String, Float>>) {
    Row(GlanceModifier.fillMaxWidth()) {
        week.forEachIndexed { i, (letter, p) ->
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(GlanceModifier.width(6.dp).height(36.dp).cornerRadius(3.dp).background(Track), contentAlignment = Alignment.BottomCenter) {
                    val h = (36 * p).toInt()
                    if (h > 0) Box(GlanceModifier.width(6.dp).height(h.dp).cornerRadius(3.dp).background(if (i == week.size - 1) Jade else Muted)) {}
                }
                Spacer(GlanceModifier.height(4.dp))
                Text(letter, style = TextStyle(color = ColorProvider(if (i == week.size - 1) Text1 else Muted), fontSize = 11.sp))
            }
        }
    }
}

class PlacarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlacarWidget()
}
