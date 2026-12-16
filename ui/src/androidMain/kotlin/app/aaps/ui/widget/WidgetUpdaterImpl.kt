package app.aaps.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.SizeF
import android.view.Display
import androidx.core.os.BundleCompat
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.runComposition
import app.aaps.core.interfaces.logging.AAPSLogger
import app.aaps.core.interfaces.logging.LTag
import app.aaps.core.interfaces.widget.WidgetUpdater
import app.aaps.ui.widget.glance.AapsGlanceWidget
import app.aaps.ui.widget.glance.BgGraphGlanceWidget
import app.aaps.ui.widget.glance.CompactBgGlanceWidget
import app.aaps.ui.widget.glance.GlucoseCircleGlanceWidget
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
@Inject
class WidgetUpdaterImpl(
    private val context: Context,
    private val aapsLogger: AAPSLogger,
    private val scope: CoroutineScope
) : WidgetUpdater {

    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val gate = ScreenOffGate()
    private val renderMutex = Mutex()
    private val glanceDispatcher = Dispatchers.Default.limitedParallelism(1)
    private val reportedSizes = mutableMapOf<Int, String>()

    init {
        displayManager.registerDisplayListener(
            object : DisplayManager.DisplayListener {
                override fun onDisplayChanged(displayId: Int) {
                    if (isAnyDisplayOn() && gate.displayTurnedOn()) runUpdate("DisplayOn")
                }

                override fun onDisplayAdded(displayId: Int) {}
                override fun onDisplayRemoved(displayId: Int) {}
            },
            Handler(Looper.getMainLooper())
        )
    }

    private fun isAnyDisplayOn(): Boolean = displayManager.displays.any { it.state !in NOT_SHOWING_WIDGETS }

    override fun update(from: String) {
        if (!gate.request(isAnyDisplayOn())) {
            aapsLogger.debug(LTag.WIDGET, "updateWidget $from held back, no display is on")
            return
        }
        runUpdate(from)
    }

    private fun runUpdate(from: String) {
        // Dispara o SmallWidget imediatamente sem esperar a fila do Glance
        runCatching { triggerSmallWidgetUpdate() }
            .onFailure { aapsLogger.error(LTag.WIDGET, "updateSmallWidget failed: ${it.message}", it) }

        scope.launch {
            aapsLogger.debug(LTag.WIDGET, "updateWidget $from")
            renderMutex.withLock {
                render(AapsGlanceWidget())
                render(BgGraphGlanceWidget())
                render(CompactBgGlanceWidget())
                render(GlucoseCircleGlanceWidget())
            }
        }
    }

    @OptIn(ExperimentalGlanceApi::class)
    private suspend fun render(widget: GlanceAppWidget) = withContext(glanceDispatcher) {
        val name = widget::class.simpleName
        try {
            val glanceManager = GlanceAppWidgetManager(context)
            val glanceIds = glanceManager.getGlanceIds(widget.javaClass)
            if (glanceIds.isEmpty()) return@withContext

            val appWidgetManager = AppWidgetManager.getInstance(context)
            for (glanceId in glanceIds) {
                val appWidgetId = glanceManager.getAppWidgetId(glanceId)
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                logReportedSize(name, appWidgetId, options)
                coroutineScope {
                    val frames = Channel<Unit>(Channel.CONFLATED)
                    val session = launch {
                        widget.runComposition(context, glanceId, options)
                            .collect { views ->
                                appWidgetManager.updateAppWidget(appWidgetId, views)
                                frames.send(Unit)
                            }
                    }
                    val finished = withTimeoutOrNull(DRAW_TIMEOUT_MS) {
                        frames.receive()
                        while (withTimeoutOrNull(SAVE_WAIT_MS) { frames.receive() } != null) continue
                    }
                    if (finished == null) aapsLogger.warn(LTag.WIDGET, "updateWidget $name: not finished drawing in $DRAW_TIMEOUT_MS ms")
                    session.cancel()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            aapsLogger.error(LTag.WIDGET, "updateWidget $name failed: ${e.message}", e)
        }
    }

    private fun logReportedSize(name: String?, appWidgetId: Int, options: Bundle) {
        val sizes = BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        val reported = "sizes=$sizes min=${minWidth}x$minHeight max=${maxWidth}x$maxHeight"
        if (reportedSizes.put(appWidgetId, reported) != reported)
            aapsLogger.debug(LTag.WIDGET, "updateWidget $name id=$appWidgetId launcher reports $reported")
    }

    private fun triggerSmallWidgetUpdate() {
        val component = ComponentName(context, SmallWidget::class.java)
        val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(component)
        if (ids.isEmpty()) return
        val intent = Intent(context, SmallWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    }

    private companion object {
        val NOT_SHOWING_WIDGETS = setOf(Display.STATE_OFF, Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND)
        const val SAVE_WAIT_MS = 150L
        const val DRAW_TIMEOUT_MS = 15_000L
    }
}
