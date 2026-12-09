// SPDX-License-Identifier: GPL-3.0-or-later
package dev.armine

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.StatFs
import android.util.AtomicFile
import android.view.View
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.Instant
import java.util.Locale
import org.json.JSONObject

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val localLog = SessionLog()
    private lateinit var power: PowerManager
    private lateinit var device: Device
    private lateinit var details: TextView
    private lateinit var metrics: TextView
    private lateinit var status: TextView
    private lateinit var logs: TextView
    private lateinit var poolLabel: TextView
    private lateinit var consent: CheckBox
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var benchmarkButton: Button
    private lateinit var settingsButton: Button
    private lateinit var exportButton: Button
    private lateinit var coinLabel: TextView
    private var coin = Coin.BCH
    private var endpoint = coin.endpoint
    private var wallet = ""
    private var parentWallet = ""
    private var threads = 1
    private var session: MiningSession? = null
    private var lastBenchmark: String? = null
    private var lastHashes = 0L
    private var lastSample = 0L
    private var peak = 0.0
    private var peakThermal: Int? = null
    private var peakBattery: Int? = null
    private var throttled = false
    private var selfTest: Boolean? = null
    private var visible = false
    private val mint = Color.rgb(140, 235, 195)
    private val surface = Color.rgb(23, 38, 43)

    private val thermalListener = PowerManager.OnThermalStatusChangedListener { thermal ->
        val sample = device.safety(thermal)
        observe(sample)
        session?.applySafety(sample)
    }
    private val refresh = object : Runnable {
        override fun run() {
            if (!visible) return
            render()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        power = getSystemService(PowerManager::class.java)
        device = Device()
        lastBenchmark = runCatching { benchmarkFile().openRead().bufferedReader().use { it.readText() } }.getOrNull()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(13, 24, 28))
            addView(root)
            isFillViewport = true
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                }
                insets
            }
        }
        setContentView(scroll)

        label(root, "ARMine", 36, mint).apply { setTypeface(typeface, Typeface.BOLD) }
        coinLabel = label(root, "", 16, Color.LTGRAY)
        status = label(root, "Idle", 19, mint)
        metrics = label(root, "", 16, Color.WHITE, panel = true)
        poolLabel = label(root, "", 15, Color.LTGRAY)
        consent = CheckBox(this).apply {
            text = "I have permission to use this phone and will monitor its temperature."
            buttonTintList = ColorStateList.valueOf(mint)
            setTextColor(Color.WHITE)
            root.addView(this)
            setOnCheckedChangeListener { _, _ -> updateButtons() }
        }
        val actions = row(root)
        startButton = button(actions, "Start") { begin(Mode.LIVE) }
        stopButton = button(actions, "Stop") { stopSession("Stopped by user") }
        stopButton.contentDescription = "Stop mining or benchmark immediately"
        val tools = row(root)
        benchmarkButton = button(tools, "Benchmark") { chooseBenchmark() }
        settingsButton = button(tools, "Settings") { settings() }
        val more = row(root)
        button(more, "Device Check") { checkDevice() }
        exportButton = button(more, "Export JSON") { exportBenchmark() }

        details = label(root, "", 15, Color.WHITE, panel = true)
        label(root, "Session log", 17, mint)
        logs = label(root, "", 13, Color.LTGRAY, panel = true)
        button(row(root), "About & licenses") { legal() }
        render()
    }

    override fun onResume() {
        super.onResume()
        visible = true
        runCatching { power.addThermalStatusListener(thermalListener) }
        handler.post(refresh)
    }

    override fun onPause() {
        visible = false
        pendingBenchmark = null
        consent.isChecked = false
        handler.removeCallbacks(refresh)
        runCatching { power.removeThermalStatusListener(thermalListener) }
        stopSession("App left the foreground")
        super.onPause()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val obscured = MotionEvent.FLAG_WINDOW_IS_OBSCURED or MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED
        if (event.flags and obscured != 0) return true
        return super.dispatchTouchEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && session?.stopping() == false) stopSession("App lost window focus")
        if (hasFocus) startPendingBenchmark()
    }

    private fun updateButtons() {
        if (!::exportButton.isInitialized) return
        val busy = session != null
        startButton.isEnabled = !busy && consent.isChecked
        benchmarkButton.isEnabled = !busy && consent.isChecked
        stopButton.isEnabled = busy
        settingsButton.isEnabled = !busy
        consent.isEnabled = !busy
        exportButton.isEnabled = !busy && lastBenchmark != null
    }

    private fun begin(mode: Mode) {
        if (!visible || !hasWindowFocus() || session != null || !consent.isChecked) return
        if (!device.supportsRuntime()) return showStatus("UNSUPPORTED · review Device Check")
        val sample = device.safety()
        val limit = sample.limit(threads)
        if (limit == 0) return showStatus("Safety conditions prevent starting")
        val config = if (mode == Mode.LIVE) {
            if (!device.online()) return showStatus("Validated network unavailable")
            try {
                PoolConfig.parse(endpoint, wallet, coin, parentWallet)
            } catch (error: IllegalArgumentException) {
                return showStatus(error.message ?: "Invalid pool settings")
            }
        } else null
        if (!checkNative()) return showStatus("Native self-test failed")
        peak = 0.0
        peakThermal = sample.thermal
        peakBattery = sample.batteryTenths
        throttled = limit < threads
        lastHashes = 0
        lastSample = System.nanoTime()
        val current = MiningSession(mode, threads, limit, config, localLog, coin)
        session = current
        consent.isChecked = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        current.startWork()
        status.text = if (mode == Mode.LIVE) "I/O and hashing active when work arrives" else "Offline benchmark running"
        updateButtons()
    }

    private fun stopSession(reason: String) {
        session?.stop(reason)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (visible) render()
    }

    private fun observe(sample: SafetySample) {
        val current = session ?: return
        if (current.stopping()) return
        sample.thermal?.let { peakThermal = maxOf(peakThermal ?: it, it) }
        sample.batteryTenths?.let { peakBattery = maxOf(peakBattery ?: it, it) }
        throttled = throttled || sample.limit(current.requested) in 1 until current.requested
    }

    private fun render() {
        val sample = device.safety()
        val current = session
        val now = System.nanoTime()
        observe(sample)
        current?.applySafety(sample)
        if (current != null) {
            val elapsed = current.seconds()
            val total = current.hashes.get()
            val delta = (now - lastSample) / 1e9
            val rate = if (delta > 0.05 && !current.stopping()) (total - lastHashes) / delta else 0.0
            if (delta >= 0.4 && !current.stopping()) peak = maxOf(peak, rate)
            lastSample = now
            lastHashes = total
            val average = if (elapsed > 0) total / elapsed else 0.0
            metrics.text = metrics(rate, average, current.workers.get(), elapsed, current.accepted.get(), current.rejected.get())
            if (current.stopping()) {
                status.text = current.reason.get()
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (current.finished()) {
                    if (total > 0) saveBenchmark(current, sample, average)
                    session = null
                }
            }
        } else if (metrics.text.isEmpty()) {
            metrics.text = metrics(0.0, 0.0, 0, 0.0, 0, 0)
        }
        coinLabel.text = "${coin.label} (${coin.name})  ·  ${coin.algorithm.label}  ·  ARM64"
        poolLabel.text = "Connection  ${current?.connectionState() ?: "Idle"}\n" +
            "Pool  ${endpoint.ifBlank { "Enter a direct TLS endpoint" }}\n" +
            "Public wallet  ${wallet.ifBlank { "Enter in Settings" }}"
        val feature = if (selfTest == true) NativeMiner.pathName() else "Run Device Check"
        val thermal = sample.thermal?.let(::thermalName) ?: "Unavailable"
        details.text = "${device.model}  ·  Android ${Build.VERSION.RELEASE}\n" +
            "SoC ${device.soc}  ·  ${Build.SUPPORTED_ABIS.joinToString()}\n" +
            "${device.cores} logical CPUs  ·  $feature\n" +
            "Available RAM ${device.freeRam() / 1_048_576} MiB  ·  Storage ${device.disk() / 1_048_576} MiB\n" +
            "Android thermal $thermal  ·  Battery ${sample.batteryTenths?.let { "${it / 10.0} °C" } ?: "Unavailable"}" +
            "  ·  ${sample.percent?.let { "$it%" } ?: "Charge unavailable"}\n" +
            "Battery saver ${if (sample.saver) "on" else "off"}  ·  Power N/A"
        logs.text = localLog.text().ifBlank { "Waiting for a user-started session" }
        updateButtons()
    }

    private fun metrics(rate: Double, average: Double, active: Int, elapsed: Double, ok: Long, failed: Long): String =
        String.format(Locale.ROOT,
            "Current  %,.0f H/s\nAverage  %,.0f H/s\nAccepted  %,d     Rejected  %,d\n" +
                "Active threads  %d     Duration  %.1f s\nEstimated profitability  N/A",
            rate, average, ok, failed, active, elapsed)

    private fun checkNative(): Boolean {
        if (selfTest == null) selfTest = runCatching { NativeMiner.selfTest() }.getOrDefault(false)
        return selfTest == true
    }

    private fun checkDevice() {
        val sample = device.safety()
        val result = when {
            !device.supportsRuntime() || !checkNative() -> "UNSUPPORTED"
            sample.thermal == null || sample.batteryTenths == null || sample.percent == null -> "UNKNOWN"
            else -> "COMPATIBLE_UNTESTED"
        }
        val net = if (device.online()) "Validated" else "Unavailable"
        AlertDialog.Builder(this)
            .setTitle(result)
            .setMessage("API ${Build.VERSION.SDK_INT}\nNative engine self-test: ${selfTest ?: "not run"}\n" +
                "Total RAM: ${device.totalRam() / 1_048_576} MiB\nNetwork: $net\n" +
                "Thermal API: ${sample.thermal?.let(::thermalName) ?: "Unavailable"}\n" +
                "Currently allowed threads: ${sample.limit(threads)}\nA VERIFIED model requires physical test evidence.")
            .setPositiveButton("Done", null).show()
        render()
    }

    private fun chooseBenchmark() {
        AlertDialog.Builder(this).setTitle("Offline benchmark")
            .setItems(arrayOf("Smoke · 15 seconds", "Sustained · 180 seconds")) { dialog, which ->
                dialog.dismiss()
                // A dialog briefly owns focus. Start only once focus has returned to this Activity.
                pendingBenchmark = if (which == 0) Mode.SMOKE else Mode.SUSTAINED
                handler.post { startPendingBenchmark() }
            }.show()
    }

    private var pendingBenchmark: Mode? = null
    private fun startPendingBenchmark() {
        if (!visible) {
            pendingBenchmark = null
            return
        }
        if (hasWindowFocus()) {
            pendingBenchmark?.let {
                pendingBenchmark = null
                begin(it)
            }
        }
    }

    private fun settings() {
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(6), dp(20), dp(6))
        }
        fun input(hint: String, value: String, type: Int): EditText = EditText(this).apply {
            this.hint = hint
            setText(value)
            setSingleLine(true)
            inputType = type or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            fields.addView(this)
        }
        val selector = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                Coin.entries.map { "${it.name} · ${it.label}" })
            setSelection(coin.ordinal)
            fields.addView(this)
        }
        var selected = coin
        val poolField = input("TLS pool URL", endpoint, android.text.InputType.TYPE_CLASS_TEXT)
        val walletField = input("${coin.walletLabel} (public)", wallet, android.text.InputType.TYPE_CLASS_TEXT)
        val cap = threadLimit(device.cores)
        val parentField = input("LTC parent wallet (public Base58Check)", parentWallet,
            android.text.InputType.TYPE_CLASS_TEXT)
        parentField.visibility = if (coin == Coin.DOGE) View.VISIBLE else View.GONE
        poolField.isEnabled = coin != Coin.DOGE
        val threadField = input("CPU threads (1–$cap)", threads.toString(), android.text.InputType.TYPE_CLASS_NUMBER)
        selector.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val next = Coin.entries[position]
                if (next == selected) return
                selected = next
                poolField.setText(next.endpoint)
                walletField.setText("")
                walletField.hint = "${next.walletLabel} (public)"
                parentField.setText("")
                parentField.visibility = if (next == Coin.DOGE) View.VISIBLE else View.GONE
                poolField.isEnabled = next != Coin.DOGE
            }
        }
        val dialog = AlertDialog.Builder(this).setTitle("Settings").setView(fields)
            .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val count = threadField.text.toString().toIntOrNull()
                if (count == null || count !in 1..cap) {
                    threadField.error = "Enter a number from 1 to $cap"
                    return@setOnClickListener
                }
                val address = walletField.text.toString().trim()
                val url = poolField.text.toString().trim()
                val parent = parentField.text.toString().trim()
                try {
                    // A blank wallet is used by the offline benchmark only.
                    if (address.isNotEmpty() && (selected != Coin.DOGE || parent.isNotEmpty()))
                        PoolConfig.parse(url, address, selected, parent)
                    else if (address.isNotEmpty()) selected.wallet(address)
                    else if (url.isNotEmpty()) PoolConfig.validateEndpoint(url)
                } catch (error: IllegalArgumentException) {
                    walletField.error = error.message
                    return@setOnClickListener
                }
                coin = selected
                endpoint = url
                wallet = if (address.isNotEmpty()) selected.wallet(address) else ""
                parentWallet = if (selected == Coin.DOGE) parent else ""
                threads = count
                render()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun exportBenchmark() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "armine-session.json")
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, 11)
    }

    @Deprecated("Platform callback for the Storage Access Framework")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 11 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val report = lastBenchmark ?: return
            val saved = runCatching {
                checkNotNull(contentResolver.openOutputStream(uri)).use { it.write(report.toByteArray()) }
            }.isSuccess
            showStatus(if (saved) "Benchmark JSON exported" else "Benchmark export failed")
        }
    }

    private fun saveBenchmark(current: MiningSession, sample: SafetySample, average: Double) {
        lastBenchmark = JSONObject()
            .put("mode", current.mode.name)
            .put("device_model", device.model).put("soc", device.soc)
            .put("android_version", Build.VERSION.RELEASE).put("ram_bytes", device.totalRam())
            .put("coin", current.coin.name).put("algorithm", current.coin.algorithm.label).put("native_path", NativeMiner.algorithmPath(current.coin.algorithm))
            .put("requested_threads", current.requested).put("peak_active_threads", current.peakWorkers.get())
            .put("duration_seconds", current.seconds())
            .put("hashes", current.hashes.get()).put("average_hashrate", average).put("peak_hashrate", peak)
            .put("thermal_status", sample.thermal ?: JSONObject.NULL)
            .put("peak_thermal_status", peakThermal ?: JSONObject.NULL)
            .put("battery_temperature_c", sample.batteryTenths?.div(10.0) ?: JSONObject.NULL)
            .put("peak_battery_temperature_c", peakBattery?.div(10.0) ?: JSONObject.NULL)
            .put("throttled", throttled).put("outcome", current.reason.get())
            .put("measured_power_watts", JSONObject.NULL).put("estimated_power_watts", JSONObject.NULL)
            .put("accepted_shares", if (current.mode == Mode.LIVE) current.accepted.get() else JSONObject.NULL)
            .put("rejected_shares", if (current.mode == Mode.LIVE) current.rejected.get() else JSONObject.NULL)
            .put("software_version", BuildConfig.VERSION_NAME).put("git_commit", BuildConfig.GIT_SHA)
            .put("measurement_date", Instant.now().toString())
            .put("test_environment", if (current.mode == Mode.LIVE) "Android live pool" else "Android offline")
            .put("physical_device_provenance", "UNVERIFIED")
            .put("data_source", "ARMINE_MEASURED").toString(2)
        val file = benchmarkFile()
        runCatching {
            val output = file.startWrite()
            try {
                output.write(checkNotNull(lastBenchmark).toByteArray())
                file.finishWrite(output)
            } catch (failure: java.io.IOException) {
                file.failWrite(output)
                throw failure
            }
        }.onFailure { localLog.add("Private benchmark file could not be saved") }
    }

    private fun benchmarkFile() = AtomicFile(filesDir.resolve("latest-benchmark.json"))

    private fun legal() {
        val text = "ARMine ${BuildConfig.VERSION_NAME}\n\n" +
            "Uses SHA-256 and Scrypt code from Primo ARM Miner by PrimoLab (primolab.dev). ARMine is a separate modified work.\n\n" +
            assets.open("THIRD_PARTY_NOTICES.md").bufferedReader().use { it.readText() }
        AlertDialog.Builder(this).setTitle("GPL-3.0-or-later").setMessage(text)
            .setNeutralButton("GPL text") { _, _ ->
                AlertDialog.Builder(this).setTitle("GNU General Public License")
                    .setMessage(assets.open("LICENSE").bufferedReader().use { it.readText() })
                    .setPositiveButton("Done", null).show()
            }
            .setPositiveButton("Done", null).show()
    }

    private fun showStatus(message: String) { status.text = message }

    private fun label(root: LinearLayout, content: String, size: Int, color: Int, panel: Boolean = false): TextView =
        TextView(this).apply {
            text = content
            textSize = size.toFloat()
            setTextColor(color)
            setPadding(dp(if (panel) 12 else 0), dp(9), dp(if (panel) 12 else 0), dp(9))
            if (panel) setBackgroundColor(surface)
            root.addView(this)
        }

    private fun row(root: LinearLayout) = LinearLayout(this).also { root.addView(it) }
    private fun button(row: LinearLayout, name: String, action: () -> Unit) = Button(this).apply {
        text = name
        isAllCaps = false
        setOnClickListener { action() }
        row.addView(this, LinearLayout.LayoutParams(0, dp(54), 1f))
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun thermalName(value: Int): String = listOf("None", "Light", "Moderate", "Severe",
        "Critical", "Emergency", "Shutdown").getOrElse(value) { "Unavailable" }

    private inner class Device {
        val model = "${Build.MANUFACTURER} ${Build.MODEL}"
        val soc = if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL !in listOf("", "unknown")) Build.SOC_MODEL else "Unavailable"
        val cores = Runtime.getRuntime().availableProcessors()

        private fun ram(): ActivityManager.MemoryInfo = ActivityManager.MemoryInfo().also {
            getSystemService(ActivityManager::class.java).getMemoryInfo(it)
        }
        fun freeRam(): Long = ram().availMem
        fun totalRam(): Long = ram().totalMem
        fun disk(): Long = runCatching { StatFs(filesDir.path).availableBytes }.getOrDefault(0)
        fun supportsRuntime(): Boolean = runtimeSupported(Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS.toList(),
            cores, totalRam(), disk())
        fun online(): Boolean {
            val manager = getSystemService(ConnectivityManager::class.java)
            return manager.getNetworkCapabilities(manager.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        }

        fun safety(knownThermal: Int? = null): SafetySample {
            val thermal = knownThermal ?: runCatching { power.currentThermalStatus }.getOrNull()
            val battery = runCatching { registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
            val valid = battery?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false) == true
            val temp = if (valid && battery.hasExtra(BatteryManager.EXTRA_TEMPERATURE))
                battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE).takeIf { it in -100..800 } else null
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val percent = if (valid && scale > 0 && level in 0..scale) (100L * level / scale).toInt() else null
            return SafetySample(thermal?.takeIf { it in 0..6 }, temp, power.isPowerSaveMode, percent)
        }
    }
}
