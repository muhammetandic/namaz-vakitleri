package com.anttech.prayertimes.features.widget

import android.view.View
import android.widget.RemoteViews
import java.time.format.DateTimeFormatter

/**
 * Ortak widget satır renderer'ı. Küçük ve büyük widget'ların vakit satırlarını
 * aynı kurmayla çizer; renkler `@color` kaynaklarından geldiği için tema
 * değişiminde yeniden derleme gerekmez.
 */
internal object WidgetRenderer {

    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    internal fun renderPrayerEntries(
        views: RemoteViews,
        entries: List<PrayerTimeEntry>,
        nameNormal: IntArray,
        timeNormal: IntArray,
        nameActive: IntArray,
        timeActive: IntArray,
        cellNormal: IntArray,
        cellActive: IntArray,
    ) {
        entries.forEachIndexed { index, entry ->
            val name = entry.type.turkishName
            val time = entry.time.format(timeFormat)

            views.setTextViewText(nameNormal[index], name)
            views.setTextViewText(timeNormal[index], time)
            views.setTextViewText(nameActive[index], name)
            views.setTextViewText(timeActive[index], time)

            if (entry.isActive) {
                views.setViewVisibility(cellNormal[index], View.GONE)
                views.setViewVisibility(cellActive[index], View.VISIBLE)
            } else {
                views.setViewVisibility(cellNormal[index], View.VISIBLE)
                views.setViewVisibility(cellActive[index], View.GONE)
            }
        }
    }
}
