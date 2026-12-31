package com.marjan.assistant

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telephony.SmsManager
import androidx.core.content.ContextCompat

/** SOS: chune hue number ko location ke saath SMS. Confirm JS me ho chuka hota hai. */
object Sos {
    fun send(act: MainActivity, done: (String) -> Unit) {
        val number = Persona.list(act, "sos").lastOrNull()?.optString("number").orEmpty()
        if (number.isEmpty()) return done("پہلے SOS نمبر محفوظ کریں۔")
        fun has(p: String) = ContextCompat.checkSelfPermission(act, p) == PackageManager.PERMISSION_GRANTED
        val missing = listOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION).filterNot(::has)
        if (!has(Manifest.permission.SEND_SMS)) {
            act.requestPermissions(missing.toTypedArray(), 41)
            return done("SMS بھیجا نہیں گیا۔ اجازت دے کر SOS دوبارہ دبائیں۔")
        }
        if (!has(Manifest.permission.ACCESS_FINE_LOCATION) && !has(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            // location ke baghair bhi SOS rukna nahi chahiye
            sms(act, number, null, done)
            act.requestPermissions(missing.toTypedArray(), 41)
            return
        }
        locate(act) { sms(act, number, it, done) }
    }

    private fun locate(c: Context, then: (Location?) -> Unit) {
        val manager = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val handler = Handler(Looper.getMainLooper())
        var sent = false
        var listener: LocationListener? = null
        fun last() = runCatching {
            manager.getProviders(true).mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time }
        }.getOrNull()
        fun finish(found: Location?) {
            if (sent) return
            sent = true
            listener?.let { runCatching { manager.removeUpdates(it) } }
            then(found ?: last())
        }
        try {
            val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { manager.isProviderEnabled(it) } ?: return finish(null)
            listener = object : LocationListener {
                override fun onLocationChanged(location: Location) = finish(location)
                @Deprecated("purane Android ke liye") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            @Suppress("DEPRECATION")
            manager.requestSingleUpdate(provider, listener!!, Looper.getMainLooper())
            handler.postDelayed({ finish(null) }, 8000)
        } catch (_: SecurityException) {
            finish(null)
        }
    }

    private fun sms(act: Activity, number: String, location: Location?, done: (String) -> Unit) {
        val where = if (location == null) "Location nahi mil saki."
        else "Meri location: https://maps.google.com/?q=${location.latitude},${location.longitude}"
        val app = act.applicationContext
        val action = app.packageName + ".SOS_SENT"
        val handler = Handler(Looper.getMainLooper())
        var reported = false
        var receiver: BroadcastReceiver? = null
        fun report(text: String) {
            if (reported) return
            reported = true
            receiver?.let { runCatching { app.unregisterReceiver(it) } }
            done(text)
        }
        try {
            receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = report(
                    if (resultCode == Activity.RESULT_OK)
                        "SOS SMS بھیج دیا" + if (location == null) "، مگر location نہیں ملی۔" else "، location کے ساتھ۔"
                    else "SMS نہیں گیا! سگنل یا بیلنس دیکھیں اور خود کال کریں۔")
            }
            ContextCompat.registerReceiver(app, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
            @Suppress("DEPRECATION")
            val manager = if (Build.VERSION.SDK_INT >= 31) app.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            val parts = manager.divideMessage("SOS! Mujhe madad chahiye. $where")
            val sent = PendingIntent.getBroadcast(app, 0, Intent(action).setPackage(app.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            manager.sendMultipartTextMessage(number, null, parts, ArrayList(parts.map { sent }), null)
            handler.postDelayed({ report("SMS کی تصدیق نہیں ملی۔ Messages میں دیکھیں یا خود کال کریں۔") }, 20000)
        } catch (_: Exception) {
            report("SMS نہیں گیا! خود کال کریں۔")
        }
    }
}
