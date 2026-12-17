package com.tito.linuxos

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(15, 16, 22)
    private val surface = Color.rgb(28, 29, 38)
    private val surface2 = Color.rgb(40, 41, 52)
    private val outline = Color.rgb(72, 72, 88)
    private val violet = Color.rgb(216, 193, 255)
    private val violetDark = Color.rgb(75, 55, 107)
    private val pink = Color.rgb(255, 183, 210)
    private val mint = Color.rgb(170, 230, 207)
    private val white = Color.rgb(245, 240, 250)
    private val muted = Color.rgb(196, 192, 207)
    private val termuxPackage = "com.termux"
    private val runPermission = "com.termux.permission.RUN_COMMAND"
    private val actionResult = "com.tito.linuxos.TERMUX_RESULT"

    private lateinit var base: LinearLayout
    private lateinit var body: FrameLayout
    private lateinit var dock: LinearLayout
    private lateinit var outputView: TextView
    private lateinit var commandInput: EditText
    private lateinit var appsGrid: LinearLayout
    private var currentPage = Page.HOME
    private var allApps: List<AppEntry> = emptyList()
    private var registeredReceiver = false

    private val resultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshResultOutput()
        }
    }

    private enum class Page { HOME, KALI }
    private data class AppEntry(val label: String, val packageName: String, val className: String, val icon: android.graphics.drawable.Drawable)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setEdgeToEdge()
        allApps = queryApps()
        buildShell()
        showHome()
    }

    @Suppress("DEPRECATION")
    override fun onStart() {
        super.onStart()
        if (!registeredReceiver) {
            val filter = IntentFilter(actionResult)
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(resultReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(resultReceiver, filter)
            registeredReceiver = true
        }
    }

    override fun onStop() {
        if (registeredReceiver) {
            unregisterReceiver(resultReceiver)
            registeredReceiver = false
        }
        super.onStop()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (currentPage == Page.KALI) showHome()
        else super.onBackPressed()
    }

    override fun onResume() {
        super.onResume()
        if (::outputView.isInitialized) refreshResultOutput()
    }

    @Suppress("DEPRECATION")
    private fun setEdgeToEdge() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        }
    }

    private fun buildShell() {
        base = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(20), dp(10), dp(20), dp(8))
        }
        val initialLeft = base.paddingLeft
        val initialTop = base.paddingTop
        val initialRight = base.paddingRight
        val initialBottom = base.paddingBottom
        base.setOnApplyWindowInsetsListener { view, insets ->
            val topInset: Int
            val bottomInset: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                topInset = bars.top
                bottomInset = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                topInset = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottomInset = insets.systemWindowInsetBottom
            }
            view.setPadding(initialLeft, initialTop + topInset, initialRight, initialBottom + bottomInset)
            insets
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(14))
        }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heading.addView(text("TITO", 12f, violet, true).apply { letterSpacing = 0.18f })
        val today = SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Date())
        heading.addView(text(today, 13f, muted).apply { setPadding(0, dp(3), 0, 0) })
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(pill("KALI SPACE", pink, violetDark) { showKali() })
        base.addView(header)

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(surface2, 30, outline)
            setPadding(dp(16), 0, dp(14), 0)
            minimumHeight = dp(54)
        }
        searchRow.addView(text("⌕", 25f, violet, true).apply { gravity = Gravity.CENTER; setPadding(0, 0, dp(9), 0) })
        val search = EditText(this).apply {
            hint = "Search apps"
            textSize = 15f
            setTextColor(white)
            setHintTextColor(muted)
            background = null
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setPadding(0, dp(10), 0, dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderApps(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        searchRow.addView(search, LinearLayout.LayoutParams(0, -2, 1f))
        searchRow.addView(text("⌘", 18f, muted, true))
        base.addView(searchRow)

        body = FrameLayout(this)
        base.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(surface, 30, outline)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            minimumHeight = dp(76)
        }
        base.addView(dock, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        setContentView(base)
        refreshDock()
    }

    private fun showHome() {
        currentPage = Page.HOME
        body.removeAllViews()
        val scroller = ScrollView(this).apply { isFillViewport = false; clipToPadding = false; setPadding(0, dp(16), 0, dp(8)) }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val intro = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(3), dp(4), dp(14)) }
        intro.addView(text("Your space, your way", 27f, white, true))
        intro.addView(text("Android home  •  Kali tools when you need them", 14f, muted).apply { setPadding(0, dp(5), 0, 0) })
        content.addView(intro)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(47, 39, 62), 28, Color.rgb(101, 81, 126))
            setPadding(dp(18), dp(17), dp(16), dp(17))
            isClickable = true
            isFocusable = true
            setOnClickListener { showKali() }
        }
        val heroCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heroCopy.addView(text("KALI WORKSPACE", 11f, pink, true).apply { letterSpacing = 0.11f })
        heroCopy.addView(text("Open your Linux tools", 19f, white, true).apply { setPadding(0, dp(6), 0, dp(3)) })
        heroCopy.addView(text("NetHunter runs inside Termux. Android stays in charge.", 12f, muted))
        hero.addView(heroCopy, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(text("›", 32f, pink, true).apply { gravity = Gravity.CENTER; setPadding(dp(10), 0, dp(2), 0) })
        content.addView(hero)

        val appsHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(22), dp(4), dp(8))
        }
        appsHeader.addView(text("Your apps", 18f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        appsHeader.addView(text("${allApps.size} installed", 12f, muted))
        content.addView(appsHeader)
        appsGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(appsGrid)
        scroller.addView(content)
        body.addView(scroller)
        renderApps("")
        refreshDock()
    }

    private fun renderApps(filter: String) {
        if (!::appsGrid.isInitialized) return
        appsGrid.removeAllViews()
        val q = filter.trim().lowercase(Locale.getDefault())
        val shown = allApps.filter { q.isEmpty() || it.label.lowercase(Locale.getDefault()).contains(q) }
        if (shown.isEmpty()) {
            appsGrid.addView(text("No matching apps", 14f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(26), 0, dp(26))
            })
            return
        }
        val columns = 4
        shown.chunked(columns).forEachIndexed { rowIndex, entries ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
            entries.forEach { entry -> row.addView(appTile(entry), LinearLayout.LayoutParams(0, dp(106), 1f)) }
            repeat(columns - entries.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(106), 1f)) }
            appsGrid.addView(row)
        }
    }

    private fun appTile(entry: AppEntry): View {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(8), dp(2), dp(6))
            isClickable = true
            isFocusable = true
            contentDescription = entry.label
            setOnClickListener { launchApp(entry) }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(entry.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = entry.label
        }
        item.addView(icon, LinearLayout.LayoutParams(dp(50), dp(50)))
        item.addView(text(entry.label, 11f, white).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(6), 0, 0)
        })
        return item
    }

    private fun showKali() {
        currentPage = Page.KALI
        body.removeAllViews()
        val scroller = ScrollView(this).apply { clipToPadding = false; setPadding(0, dp(16), 0, dp(10)) }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(text("Kali workspace", 27f, white, true).apply { setPadding(dp(4), 0, 0, dp(5)) })
        content.addView(text("Quick actions for your Termux-hosted environment.", 13f, muted).apply { setPadding(dp(4), 0, 0, dp(16)) })

        val terminalCard = card()
        terminalCard.addView(text("TERMINAL", 11f, mint, true).apply { letterSpacing = 0.1f })
        terminalCard.addView(text("Enter NetHunter", 20f, white, true).apply { setPadding(0, dp(6), 0, dp(4)) })
        terminalCard.addView(text("Opens Termux and starts the Kali shell.", 13f, muted))
        terminalCard.addView(actionButton("Open Kali terminal", violet) { runInteractive("nethunter", "Open Kali terminal") }.apply { setPadding(0, dp(14), 0, 0) })
        content.addView(terminalCard)

        content.addView(text("Quick actions", 18f, white, true).apply { setPadding(dp(4), dp(20), 0, dp(8)) })
        content.addView(actionCard("Install NetHunter Rootless", "Run the official installer in Termux", "INSTALL", pink) {
            val cmd = "termux-setup-storage && pkg update -y && pkg install -y wget && wget -O install-nethunter-termux https://offs.ec/2MceZWr && chmod +x install-nethunter-termux && ./install-nethunter-termux"
            runInteractive(cmd, "Install NetHunter Rootless")
        })
        content.addView(actionCard("Start KeX desktop", "Run the Kali desktop session", "DESKTOP", violet) {
            runInteractive("nethunter kex &", "Start KeX")
        })
        content.addView(actionCard("nmap", "Open the network mapper in Kali", "TOOL", mint) {
            runInteractive("nethunter nmap", "Launch nmap")
        })
        content.addView(actionCard("sqlmap", "Open the SQL injection testing tool", "TOOL", pink) {
            runInteractive("nethunter sqlmap --help", "Launch sqlmap")
        })
        content.addView(actionCard("Metasploit", "Start the Metasploit console", "TOOL", violet) {
            runInteractive("nethunter msfconsole", "Launch Metasploit")
        })

        val runner = card().apply { setPadding(dp(16), dp(16), dp(16), dp(16)) }
        runner.addView(text("COMMAND RUNNER", 11f, mint, true).apply { letterSpacing = 0.1f })
        runner.addView(text("Run a non-interactive command", 17f, white, true).apply { setPadding(0, dp(6), 0, dp(4)) })
        runner.addView(text("Try help, status or device without Termux. Other commands run in Termux and return output here.", 12f, muted))
        commandInput = EditText(this).apply {
            hint = "help, status, device, or a Termux command"
            setTextColor(white)
            setHintTextColor(muted)
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = rounded(surface2, 16, outline)
            setText("status")
        }
        runner.addView(commandInput, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        runner.addView(actionButton("Run command", mint) { runFromInput() }.apply { setPadding(0, dp(10), 0, dp(6)) })
        outputView = TextView(this).apply {
            text = "Ready. Local commands: help, status, device."
            textSize = 12f
            setTextColor(mint)
            typeface = Typeface.MONOSPACE
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.rgb(17, 22, 23), 14, Color.rgb(49, 72, 65))
            minHeight = dp(72)
            setTextIsSelectable(true)
        }
        runner.addView(outputView, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        content.addView(runner, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        content.addView(text("Before running Kali", 17f, white, true).apply { setPadding(dp(4), dp(20), 0, dp(8)) })
        content.addView(actionCard("Termux setup", "Install Termux, then grant command access", "GUIDE", muted) {
            showTermuxGuide()
        })
        content.addView(text("This app is a home-screen launcher. It does not bundle Kali, replace Android, or grant root access.", 12f, muted).apply {
            setPadding(dp(5), dp(8), dp(5), dp(20))
        })
        scroller.addView(content)
        body.addView(scroller)
        refreshDock()
        refreshResultOutput()
    }

    private fun runFromInput() {
        val command = commandInput.text?.toString()?.trim().orEmpty()
        if (command.isBlank()) {
            showOutput("Type a command first.")
            return
        }
        when (command.lowercase(Locale.ROOT)) {
            "help", "?" -> showOutput(
                "Local commands\n  help    show this list\n  status  check local Termux availability\n  device  show Android device details\n\nOther input is sent to Termux with RUN_COMMAND. Requires Termux, its external-command permission, and allow-external-apps=true."
            )
            "status" -> showOutput(localStatus())
            "device" -> showOutput(deviceDetails())
            "install" -> showTermuxGuide()
            else -> {
                hideKeyboard()
                runBackground(command, "Command runner")
            }
        }
    }

    private fun runInteractive(command: String, label: String) {
        hideKeyboard()
        if (!ensureTermuxReady()) return
        if (checkSelfPermission(runPermission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(runPermission), REQUEST_TERMUX_PERMISSION)
            showOutput("Waiting for Termux command permission. If Android does not show a prompt, open Termux setup for the manual steps.")
            return
        }
        sendTermuxCommand(command, label, background = false)
    }

    private fun runBackground(command: String, label: String) {
        if (!ensureTermuxReady()) return
        if (checkSelfPermission(runPermission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(runPermission), REQUEST_TERMUX_PERMISSION)
            showOutput("Waiting for Termux command permission. Grant it, then run this command again.")
            return
        }
        sendTermuxCommand(command, label, background = true)
    }

    private fun ensureTermuxReady(): Boolean {
        if (!isPackageInstalled(termuxPackage)) {
            showTermuxGuide()
            showOutput("Termux is not installed. Install and configure it first, then try again.")
            return false
        }
        return true
    }

    private fun sendTermuxCommand(command: String, label: String, background: Boolean) {
        val requestCode = (System.nanoTime() and 0x7fffffff).toInt().coerceAtLeast(1)
        val callback = Intent(this, TermuxResultReceiver::class.java).apply {
            action = actionResult
            putExtra(TermuxResultReceiver.EXTRA_REQUEST_CODE, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            callback,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_MUTABLE
        )
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setClassName(termuxPackage, "com.termux.app.RunCommandService")
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", command))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", background)
            putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
            putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL", label)
            putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pendingIntent)
        }
        try {
            showOutput("Sent to Termux: $label\nWaiting for command output…")
            startService(intent)
        } catch (e: SecurityException) {
            showOutput("Termux blocked the command. Allow the Run commands in Termux permission for this app and set allow-external-apps=true in Termux.")
            showTermuxGuide()
        } catch (e: Exception) {
            showOutput("Could not start the Termux command service. Check that Termux is installed and up to date.\n${e.javaClass.simpleName}: ${e.message ?: "No details"}")
            showTermuxGuide()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_TERMUX_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showOutput("Termux command permission granted. Tap the action again to run it.")
            } else {
                showOutput("Termux command permission was not granted. Use Termux setup for the manual steps.")
                showTermuxGuide()
            }
        }
    }

    private fun refreshResultOutput() {
        if (!::outputView.isInitialized) return
        val prefs = getSharedPreferences(TermuxResultReceiver.PREFS, Context.MODE_PRIVATE)
        val result = prefs.getString(TermuxResultReceiver.KEY_RESULT, null) ?: return
        prefs.edit().remove(TermuxResultReceiver.KEY_RESULT).apply()
        showOutput(result)
    }

    private fun showOutput(value: String) {
        if (::outputView.isInitialized) outputView.text = value
    }

    private fun localStatus(): String {
        val installed = isPackageInstalled(termuxPackage)
        val permission = if (Build.VERSION.SDK_INT < 23 || checkSelfPermission(runPermission) == PackageManager.PERMISSION_GRANTED) "granted" else "not granted"
        return "Launcher: ready\nAndroid API: ${Build.VERSION.SDK_INT}\nTermux: ${if (installed) "installed" else "not installed"}\nRun-command permission: $permission\nKali environment: not checked locally${if (installed) "; use a Termux command to check" else ""}"
    }

    private fun deviceDetails(): String {
        return "Device: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nABI: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"}\nLauncher: TITO Linux OS"
    }

    private fun showTermuxGuide() {
        val guide = "1. Install the NetHunter Store from https://store.nethunter.com, then install Termux, NetHunter-KeX client, and Hacker's Keyboard from that store.\n\n2. Open Termux once and complete its initial setup.\n\n3. In Android Settings, grant TITO Linux OS the ‘Run commands in Termux environment’ permission.\n\n4. In Termux, allow external commands by adding this line to ~/.termux/termux.properties:\nallow-external-apps = true\n\n5. Reopen this launcher and try again. NetHunter and individual Kali tools are installed separately. The official installation steps are at https://www.kali.org/docs/nethunter/nethunter-rootless/."
        android.app.AlertDialog.Builder(this)
            .setTitle("Set up Termux")
            .setMessage(guide)
            .setPositiveButton("Open NetHunter Store") { _, _ ->
                safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("https://store.nethunter.com")), "Could not open the NetHunter Store page.")
            }
            .setNeutralButton("Copy steps") { _, _ -> copyText(guide); Toast.makeText(this, "Setup steps copied", Toast.LENGTH_SHORT).show() }
            .setNegativeButton("Close", null)
            .show()
    }

    @Suppress("DEPRECATION")
    private fun queryApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return try {
            packageManager.queryIntentActivities(intent, 0)
                .asSequence()
                .filter { it.activityInfo.packageName != packageName }
                .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
                .mapNotNull { resolve ->
                    try {
                        AppEntry(
                            resolve.loadLabel(packageManager)?.toString() ?: resolve.activityInfo.packageName,
                            resolve.activityInfo.packageName,
                            resolve.activityInfo.name,
                            resolve.loadIcon(packageManager)
                        )
                    } catch (_: Exception) { null }
                }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()
        } catch (_: Exception) { emptyList() }
    }

    private fun launchApp(entry: AppEntry) {
        try {
            val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(entry.packageName, entry.className))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open ${entry.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshDock() {
        if (!::dock.isInitialized) return
        dock.removeAllViews()
        val preferred = listOf("com.android.chrome", "com.google.android.apps.messaging", "com.google.android.dialer", termuxPackage)
        val entries = preferred.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }.distinctBy { it.packageName }.take(4)
        val finalEntries = if (entries.isNotEmpty()) entries else allApps.take(4)
        if (finalEntries.isEmpty()) {
            dock.addView(text("No launcher apps found", 12f, muted))
            return
        }
        finalEntries.forEach { entry ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(4), dp(14), dp(4))
                isClickable = true
                isFocusable = true
                contentDescription = "Open ${entry.label}"
                setOnClickListener { launchApp(entry) }
            }
            item.addView(ImageView(this).apply {
                setImageDrawable(entry.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(42), dp(42)))
            dock.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val kali = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(4), dp(14), dp(4))
            isClickable = true
            isFocusable = true
            contentDescription = "Open Kali workspace"
            setOnClickListener { showKali() }
        }
        kali.addView(text("⌘", 29f, pink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(42), dp(42)))
        kali.addView(text("Kali", 10f, pink, true).apply { gravity = Gravity.CENTER })
        dock.addView(kali, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun actionCard(title: String, detail: String, tag: String, tagColor: Int, action: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(14), dp(14), dp(14))
            background = rounded(surface, 21, outline)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val copy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(text(title, 15f, white, true))
        copy.addView(text(detail, 12f, muted).apply { setPadding(0, dp(4), 0, 0) })
        row.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text(tag, 10f, tagColor, true).apply {
            background = rounded(surface2, 16)
            setPadding(dp(10), dp(7), dp(10), dp(7))
        })
        return row.apply { layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) } }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(17), dp(16), dp(17), dp(16))
        background = rounded(surface, 25, outline)
    }

    private fun actionButton(label: String, color: Int, action: () -> Unit): View {
        val button = TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.rgb(25, 22, 31))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = rounded(color, 22)
            setPadding(dp(18), dp(13), dp(18), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        return button
    }

    private fun pill(label: String, foreground: Int, backgroundColor: Int, action: () -> Unit): View {
        return TextView(this).apply {
            text = label
            textSize = 10f
            setTextColor(foreground)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.08f
            background = rounded(backgroundColor, 30)
            setPadding(dp(13), dp(9), dp(13), dp(9))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pkg: String): Boolean {
        return try {
            packageManager.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) { false }
    }

    private fun hideKeyboard() {
        try {
            val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            manager.hideSoftInputFromWindow(base.windowToken, 0)
        } catch (_: Exception) { }
    }

    private fun copyText(value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("TITO Launcher", value))
    }

    private fun safeStart(intent: Intent, error: String) {
        try { startActivity(intent) } catch (_: Exception) { Toast.makeText(this, error, Toast.LENGTH_LONG).show() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_TERMUX_PERMISSION = 6701
    }
}
