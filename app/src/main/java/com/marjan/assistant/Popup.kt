package com.marjan.assistant

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.WindowManager
import org.json.JSONObject

/** Background wala popup: screen ke neeche chhoti shaffaf patti, baqi phone nazar aata aur chalta rehta hai */
class Popup(private val context: Context) {
    private var web: WebView? = null
    private var ready = false
    private val queue = ArrayList<String>()

    private val windows get() = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    @SuppressLint("SetJavaScriptEnabled")
    fun show() {
        if (web != null || Marjan.appVisible || !Settings.canDrawOverlays(context)) return
        try {
            val view = WebView(context)
            view.settings.javaScriptEnabled = true
            view.setBackgroundColor(0)
            view.isVerticalScrollBarEnabled = false
            view.addJavascriptInterface(object {
                @JavascriptInterface
                fun close() { view.post { Marjan.cancelSession() } }
            }, "PopupHost")
            view.webViewClient = object : WebViewClient() {
                override fun onPageFinished(v: WebView, url: String) {
                    ready = true
                    queue.forEach { v.evaluateJavascript(it, null) }
                    queue.clear()
                }
            }
            @Suppress("DEPRECATION")
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else WindowManager.LayoutParams.TYPE_PHONE
            windows.addView(view, WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, (300 * context.resources.displayMetrics.density).toInt(), type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM })
            web = view
            view.loadUrl("file:///android_asset/popup.html?hue=" + Kirdar.current(view.context).hue)
        } catch (_: Exception) {}
    }

    fun hide() {
        web?.let {
            try { windows.removeView(it) } catch (_: Exception) {}
            it.destroy()
        }
        web = null
        ready = false
        queue.clear()
    }

    private fun run(code: String) {
        val view = web ?: return
        if (ready) view.evaluateJavascript(code, null) else queue.add(code)
    }

    fun state(state: String) = run("JV.state(${JSONObject.quote(state)})")
    fun say(who: String, text: String) = run("JV.say(${JSONObject.quote(who)},${JSONObject.quote(text)})")
    fun partial(text: String) = run("JV.partial(${JSONObject.quote(text)})")
}
