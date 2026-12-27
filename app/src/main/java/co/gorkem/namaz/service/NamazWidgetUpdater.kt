package co.gorkem.namaz.service

import android.content.Context
import android.util.Log
import co.gorkem.namaz.BuildConfig
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object NamazWidgetUpdater {
    private const val TAG = "NamazWidgetUpdater"

    fun update(context: Context) {
        NamazWidget.clearMemoryCache()
        CoroutineScope(Dispatchers.Default).launch {
            val manager = GlanceAppWidgetManager(context)
            val widgets = listOf(NamazWidget(), NamazMiniWidget(), NamazListWidget())
            widgets.forEach { widget ->
                try {
                    val glanceIds = manager.getGlanceIds(widget::class.java)
                    glanceIds.forEach { glanceId ->
                        widget.update(context, glanceId)
                    }
                    if (BuildConfig.DEBUG && glanceIds.isNotEmpty()) {
                        Log.d(TAG, "Updated ${glanceIds.size} instance(s) of ${widget::class.java.simpleName}")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to update ${widget::class.java.simpleName}", e)
                }
            }
        }
    }
}
