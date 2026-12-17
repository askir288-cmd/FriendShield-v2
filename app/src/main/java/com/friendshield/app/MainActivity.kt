package com.friendshield.app

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvStorage: TextView
    private lateinit var tvRamTemp: TextView
    private lateinit var tvCache: TextView
    private lateinit var tvLog: TextView

    private val logs = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070B14"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 52, 40, 52)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvTitle = TextView(this).apply {
            text = "FRIENDSHIELD"
            textSize = 25f
            setTextColor(Color.parseColor("#F8FAFC"))
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        tvStatus = TextView(this).apply {
            text = "READY"
            textSize = 11f
            setTextColor(Color.parseColor("#22D3EE"))
            typeface = Typeface.DEFAULT_BOLD
            background = cardShape("#0E2233", "#1E4968", 999f)
            setPadding(24, 10, 24, 10)
        }

        header.addView(tvTitle)
        header.addView(tvStatus)

        val tvSubtitle = TextView(this).apply {
            text = "Очистка, подготовка системы и быстрые действия"
            textSize = 13.5f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 6, 0, 24)
        }

        tvStorage = infoCard()
        tvRamTemp = infoCard()
        tvCache = infoCard()

        val btnCleanCache = primaryButton("Очистить кэш приложения") {
            cleanOwnCache()
        }

        val btnPrep = secondaryButton("Подготовить к запуску") {
            prepareSystem()
        }

        val btnStorage = secondaryButton("Память и хранилище") {
            appendLog("Открыты настройки памяти и хранилища")
            startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }

        val btnApps = secondaryButton("Приложения (разгрузка и кэш)") {
            appendLog("Открыт список приложений")
            startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS))
        }

        val btnBattery = secondaryButton("Настройки батареи") {
            appendLog("Открыты настройки батареи")
            startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
        }

        val btnCopy = secondaryButton("Скопировать отчёт") {
            copyReport()
        }

        val btnClearLog = secondaryButton("Очистить журнал") {
            clearLog()
        }

        val tvLogTitle = TextView(this).apply {
            text = "ЖУРНАЛ ДЕЙСТВИЙ"
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 24, 0, 10)
        }

        tvLog = TextView(this).apply {
            background = cardShape("#0B111E", "#1A2538", 22f)
            setPadding(28, 22, 28, 22)
            textSize = 12.5f
            setTextColor(Color.parseColor("#CBD5E1"))
            setLineSpacing(6f, 1.15f)
            minHeight = 220
        }

        root.addView(header)
        root.addView(tvSubtitle)
        root.addView(tvStorage)
        root.addView(spacer(12))
        root.addView(tvRamTemp)
        root.addView(spacer(12))
        root.addView(tvCache)
        root.addView(spacer(22))
        root.addView(btnCleanCache)
        root.addView(spacer(12))
        root.addView(btnPrep)
        root.addView(spacer(12))
        root.addView(btnStorage)
        root.addView(spacer(12))
        root.addView(btnApps)
        root.addView(spacer(12))
        root.addView(btnBattery)
        root.addView(spacer(12))
        root.addView(btnCopy)
        root.addView(spacer(12))
        root.addView(btnClearLog)
        root.addView(tvLogTitle)
        root.addView(tvLog)

        scroll.addView(root)
        setContentView(scroll)

        refreshStats()
        appendLog("Старт FriendShield для Android.")
    }

    override fun onResume() {
        super.onResume()
        refreshStats()
    }

    private fun refreshStats() {
        val stat = StatFs(Environment.getDataDirectory().path)
        val gb = 1024.0 * 1024.0 * 1024.0
        val freeGb = stat.availableBytes / gb
        val totalGb = stat.totalBytes / gb
        tvStorage.text = "Память: свободно ${"%.1f".format(freeGb)} ГБ из ${"%.1f".format(totalGb)} ГБ"
        tvStorage.setTextColor(Color.parseColor("#38BDF8"))

        val actManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)
        val freeRamMb = memInfo.availMem / (1024 * 1024)

        val batIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempC = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0

        tvRamTemp.text = "Свободно ОЗУ: $freeRamMb МБ  •  Температура: ${"%.1f".format(tempC)} °C"
        tvRamTemp.setTextColor(
            if (tempC >= 40.0 || freeRamMb < 800) Color.parseColor("#FBBF24")
            else Color.parseColor("#F1F5F9")
        )

        val cacheBytes = dirSize(cacheDir) + (externalCacheDir?.let { dirSize(it) } ?: 0L)
        tvCache.text = "Кэш приложения: ${"%.1f".format(cacheBytes / 1024.0)} КБ"
        tvCache.setTextColor(Color.parseColor("#CBD5E1"))
    }

    private fun prepareSystem() {
        refreshStats()
        val actManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)
        val freeRamMb = memInfo.availMem / (1024 * 1024)

        val batIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempC = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0

        when {
            tempC >= 40.0 -> {
                tvStatus.text = "WARM"
                tvStatus.setTextColor(Color.parseColor("#F87171"))
                appendLog("Подготовка: нагрев ${"%.1f".format(tempC)} °C — лучше дать устройству остыть.")
                Toast.makeText(this, "Нагрев ${"%.1f".format(tempC)} °C", Toast.LENGTH_SHORT).show()
            }
            memInfo.lowMemory || freeRamMb < 850 -> {
                tvStatus.text = "LOW RAM"
                tvStatus.setTextColor(Color.parseColor("#FBBF24"))
                appendLog("Подготовка: свободно $freeRamMb МБ ОЗУ — открой «Приложения» для разгрузки фона.")
                Toast.makeText(this, "Мало свободной ОЗУ ($freeRamMb МБ)", Toast.LENGTH_SHORT).show()
            }
            else -> {
                tvStatus.text = "READY"
                tvStatus.setTextColor(Color.parseColor("#34D399"))
                appendLog("Подготовка пройдена: свободно $freeRamMb МБ ОЗУ, температура ${"%.1f".format(tempC)} °C.")
                Toast.makeText(this, "Готово к запуску", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cleanOwnCache() {
        val before = dirSize(cacheDir) + (externalCacheDir?.let { dirSize(it) } ?: 0L)
        deleteChildren(cacheDir)
        externalCacheDir?.let { deleteChildren(it) }
        val after = dirSize(cacheDir) + (externalCacheDir?.let { dirSize(it) } ?: 0L)
        val freedKb = ((before - after).coerceAtLeast(0L)) / 1024.0

        refreshStats()
        appendLog("Очищен кэш приложения (освобождено ${"%.1f".format(freedKb)} КБ).")
        Toast.makeText(this, "Кэш очищен (${"%.1f".format(freedKb)} КБ)", Toast.LENGTH_SHORT).show()
    }

    private fun copyReport() {
        val text = buildString {
            appendLine("FriendShield — сводка")
            appendLine(tvStorage.text)
            appendLine(tvRamTemp.text)
            appendLine(tvCache.text)
        }.trim()

        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("FriendShield", text))
        appendLog("Сводка скопирована в буфер обмена.")
        Toast.makeText(this, "Отчёт скопирован", Toast.LENGTH_SHORT).show()
    }

    private fun clearLog() {
        logs.clear()
        tvLog.text = ""
        appendLog("Журнал очищен.")
        Toast.makeText(this, "Журнал очищен", Toast.LENGTH_SHORT).show()
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }

    private fun deleteChildren(dir: File) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) child.deleteRecursively()
            else child.delete()
        }
    }

    private fun appendLog(line: String) {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logs.add(0, "[$stamp] $line")
        if (logs.size > 20) logs.removeLast()
        tvLog.text = logs.joinToString("\n")
    }

    private fun infoCard(): TextView = TextView(this).apply {
        background = cardShape("#111827", "#1E293B", 22f)
        setPadding(28, 22, 28, 22)
        textSize = 14.5f
    }

    private fun primaryButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        textSize = 15f
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.parseColor("#05101A"))
        background = cardShape("#38BDF8", "#7DD3FC", 22f)
        setPadding(26, 26, 26, 26)
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun secondaryButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.parseColor("#E2E8F0"))
        background = cardShape("#111827", "#243249", 22f)
        setPadding(24, 24, 24, 24)
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun spacer(h: Int): LinearLayout = LinearLayout(this).apply { minimumHeight = h }

    private fun cardShape(fill: String, stroke: String, radius: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fill))
            setStroke(2, Color.parseColor(stroke))
        }
}
