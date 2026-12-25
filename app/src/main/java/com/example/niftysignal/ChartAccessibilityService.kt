package com.example.niftysignal
import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
class ChartAccessibilityService : AccessibilityService() {
    private val channelId = "nifty_signal_channel"
    private val engine = SignalEngine { level -> notifyUser(level) }
    override fun onServiceConnected() {
        super.onServiceConnected()
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        val channel = NotificationChannel(channelId, "Nifty Signal", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(sound, attrs)
            enableVibration(true)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != "com.nextbillion.groww") return
        val texts = ArrayList<String>()
        collectText(root, texts)
        val price = findValue(texts, listOf("LTP", "Price", "C"))
        val vwap = findValue(texts, listOf("VWAP"))
        val ema = findValue(texts, listOf("EMA 9", "EMA9", "EMA"))
        if (price != null && vwap != null && ema != null) engine.update(price, vwap, ema)
    }
    private fun collectText(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.let { out.add(it.toString()) }
        node.contentDescription?.let { out.add(it.toString()) }
        for (i in 0 until node.childCount) collectText(node.getChild(i), out)
    }
    private fun findValue(texts: List<String>, labels: List<String>): Double? {
        val number = Regex("-?\\d+(?:\\.\\d+)?")
        for (label in labels) {
            val pattern = Regex("^" + Regex.escape(label) + "(?=\\s|:|$)", RegexOption.IGNORE_CASE)
            for ((index, raw) in texts.withIndex()) {
                val value = raw.trim()
                val match = pattern.find(value) ?: continue
                val tail = value.substring(match.range.last + 1).trim().trimStart(':').trim()
                if (label == "EMA" && tail.startsWith("9 ")) continue
                number.find(tail)?.value?.toDoubleOrNull()?.let { return it }
                if (tail.isEmpty()) texts.getOrNull(index + 1)?.trim()?.toDoubleOrNull()?.let { return it }
            }
        }
        return null
    }
    private fun notifyUser(level: Double) {
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Retest signal")
            .setContentText("Price is near the earlier high: $level")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).build()
        getSystemService(NotificationManager::class.java).notify(1, notification)
    }
    override fun onInterrupt() {}
}
