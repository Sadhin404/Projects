package com.shadhinkhan.aqiweather

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Crash safety net (added in v1.1 after the v1.0 launch crash).
 *
 * - Installs a default uncaught-exception handler that saves the stack trace
 *   to `last_crash.txt` in the app's external files dir before the process
 *   dies, then chains to the previous handler so normal crash behaviour
 *   (system dialog / process death) is preserved.
 * - On the next launch, [pendingCrash] returns the saved trace and
 *   MainActivity shows it in a plain native screen (no Compose) so the user
 *   can copy it and send it for diagnosis, then clear it and try the app.
 */
object CrashGuard {
    private const val FILE_NAME = "last_crash.txt"
    @Volatile private var installed = false

    private fun crashFile(context: Context): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(dir, FILE_NAME)
    }

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                record(appContext, throwable)
            } catch (_: Throwable) {
                // Never let the reporter itself crash the dying process.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun record(context: Context, throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val header = "AQI Weather crash report\nThread: ${Thread.currentThread().name}\n" +
            "Time: ${java.util.Date()}\n\n"
        crashFile(context).writeText(header + sw.toString())
    }

    /** Returns the saved crash trace, or null if there is none. */
    fun pendingCrash(context: Context): String? {
        val f = crashFile(context)
        return try {
            if (f.exists() && f.length() > 0) f.readText() else null
        } catch (_: Throwable) {
            null
        }
    }

    fun clear(context: Context) {
        try {
            crashFile(context).delete()
        } catch (_: Throwable) {
        }
    }

    /**
     * Plain native (no Compose) full-screen view showing a crash trace, with
     * Copy and Continue buttons. Used both for a saved crash from a previous
     * launch and for a synchronous failure while starting the Compose UI.
     */
    fun showCrashScreen(activity: MainActivity, title: String, trace: String) {
        val context: Context = activity
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 20, 28))
            setPadding(48, 64, 48, 48)
        }
        val titleView = TextView(context).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 20f
            setPadding(0, 0, 0, 24)
        }
        val traceView = TextView(context).apply {
            text = trace
            setTextColor(Color.rgb(200, 210, 225))
            textSize = 12f
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(context).apply {
            addView(traceView)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val copyBtn = Button(context).apply {
            text = "Copy crash report"
            setOnClickListener {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("AQI Weather crash", trace))
                Toast.makeText(context, "Copied — please send it to the developer", Toast.LENGTH_LONG).show()
            }
        }
        val continueBtn = Button(context).apply {
            text = "Clear & try the app"
            gravity = Gravity.CENTER
            setOnClickListener {
                clear(context)
                activity.recreate()
            }
        }
        root.addView(titleView)
        root.addView(scroll)
        root.addView(copyBtn)
        root.addView(continueBtn)
        activity.setContentView(root)
    }
}
