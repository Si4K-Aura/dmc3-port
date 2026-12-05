package com.dmc3port.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var pathInput: EditText
    private lateinit var status: TextView
    private lateinit var exeGroup: RadioGroup
    private val prefs by lazy { getSharedPreferences("dmc3", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply { text = "DMC3 Port"; textSize = 28f }

        pathInput = EditText(this).apply {
            hint = "/storage/emulated/0/Download/DMC3"
            setText(prefs.getString("game_dir", ""))
        }
        val scan = Button(this).apply { text = "Scan game folder" }
        scan.setOnClickListener { onScanClicked() }

        exeGroup = RadioGroup(this)
        exeGroup.setOnCheckedChangeListener { group, checkedId ->
            val rb = group.findViewById<RadioButton>(checkedId)
            if (rb != null) prefs.edit().putString("game_exe", rb.text.toString()).apply()
        }

        val fps = Switch(this).apply {
            text = "Show FPS"
            isChecked = prefs.getBoolean("show_fps", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_fps", on).apply() }
        }

        val gpuLabel = TextView(this).apply { text = "GPU driver"; textSize = 16f }
        val gpuGroup = RadioGroup(this)
        val turnip = RadioButton(this).apply { text = "Turnip"; id = View.generateViewId() }
        val system = RadioButton(this).apply { text = "System"; id = View.generateViewId() }
        gpuGroup.addView(turnip)
        gpuGroup.addView(system)
        gpuGroup.check(if (prefs.getString("gpu_driver", "Turnip") == "System") system.id else turnip.id)
        gpuGroup.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putString("gpu_driver", if (checked == system.id) "System" else "Turnip").apply()
        }

        val test = Button(this).apply { text = "System info + exec test" }
        test.setOnClickListener { runExecTest() }
        val glibcBtn = Button(this).apply { text = "glibc test" }
        glibcBtn.setOnClickListener { runGlibcTest() }
        val engineBtn = Button(this).apply { text = "Install engine pack" }
        engineBtn.setOnClickListener { installEngine() }
        val start = Button(this).apply { text = "Start" }
        start.setOnClickListener { onStartClicked() }
        status = TextView(this).apply { textSize = 16f }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(title)
            addView(pathInput)
            addView(scan)
            addView(exeGroup)
            addView(fps)
            addView(gpuLabel)
            addView(gpuGroup)
            addView(start)
            addView(test)
            addView(glibcBtn)
            addView(engineBtn)
            addView(status)
        }
        setContentView(ScrollView(this).apply { addView(layout) })

        val granted = checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        if (granted && pathInput.text.isNotEmpty()) scanFolder()
    }

    private fun onScanClicked() {
        val perm = Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
            scanFolder()
        } else {
            requestPermissions(arrayOf(perm, Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            scanFolder()
        } else {
            status.text = "Storage permission denied"
        }
    }

    private fun scanFolder() {
        val path = pathInput.text.toString().trim()
        val dir = File(path)
        exeGroup.removeAllViews()
        if (path.isEmpty() || !dir.isDirectory) {
            status.text = "Folder not found: " + path
            return
        }
        prefs.edit().putString("game_dir", path).apply()
        val exes = dir.listFiles { f -> f.isFile && f.name.endsWith(".exe", ignoreCase = true) }
            ?.map { it.name }?.sorted() ?: emptyList()
        if (exes.isEmpty()) {
            status.text = "Folder OK but no .exe found (or it cannot be read)"
            return
        }
        val saved = prefs.getString("game_exe", "")
        var selectedId = -1
        for (name in exes) {
            val rb = RadioButton(this).apply { text = name; id = View.generateViewId() }
            exeGroup.addView(rb)
            if (name == saved) selectedId = rb.id
        }
        if (selectedId != -1) exeGroup.check(selectedId)
        status.text = "Found " + exes.size + " exe file(s). Select the game exe."
    }

    private fun onStartClicked() {
        val dir = prefs.getString("game_dir", "") ?: ""
        val exe = prefs.getString("game_exe", "") ?: ""
        if (dir.isEmpty() || exe.isEmpty()) {
            status.text = "Choose a game folder and an exe first"
            return
        }
        val fps = if (prefs.getBoolean("show_fps", false)) "on" else "off"
        val gpu = prefs.getString("gpu_driver", "Turnip")
        status.text = "Ready to launch:\n" + dir + "/" + exe +
            "\nFPS: " + fps + "\nGPU: " + gpu +
            "\n\n(The engine is not installed yet, so nothing is started.)"
    }

    private fun runExecTest() {
        val sb = StringBuilder()
        sb.append("Android ").append(android.os.Build.VERSION.RELEASE)
            .append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\n")
        sb.append("Kernel ").append(System.getProperty("os.version")).append("\n")
        sb.append("ABI ").append(android.os.Build.SUPPORTED_ABIS.joinToString()).append("\n")
        sb.append("targetSdk ").append(applicationInfo.targetSdkVersion).append("\n")
        try {
            val dst = File(filesDir, "toybox")
            File("/system/bin/toybox").copyTo(dst, overwrite = true)
            dst.setExecutable(true)
            val p = ProcessBuilder(dst.absolutePath, "echo", "exec-from-app-storage-ok")
                .redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            val code = p.waitFor()
            sb.append("exec: ").append(out.trim()).append(" (exit ").append(code).append(")")
        } catch (e: Exception) {
            sb.append("exec FAILED: ").append(e.message)
        }
        status.text = sb.toString()
    }

    private fun runGlibcTest() {
        val src = File("/storage/emulated/0/Download/dmc3-runtime")
        val root = File(filesDir, "glibc")
        val lib = File(root, "lib")
        val bin = File(root, "bin")
        lib.mkdirs()
        bin.mkdirs()
        val sb = StringBuilder()
        try {
            for (name in listOf("ld-linux-aarch64.so.1", "libc.so.6", "libm.so.6")) {
                File(src, name).copyTo(File(lib, name), overwrite = true)
            }
            File(src, "getconf").copyTo(File(bin, "getconf"), overwrite = true)
            val loader = File(lib, "ld-linux-aarch64.so.1")
            loader.setExecutable(true)
            File(bin, "getconf").setExecutable(true)
            val pb = ProcessBuilder(
                loader.absolutePath, "--library-path", lib.absolutePath,
                File(bin, "getconf").absolutePath, "GNU_LIBC_VERSION"
            ).redirectErrorStream(true)
            pb.environment().remove("LD_PRELOAD")
            pb.environment().remove("LD_LIBRARY_PATH")
            val p = pb.start()
            val out = p.inputStream.bufferedReader().readText()
            val code = p.waitFor()
            sb.append("glibc: ").append(out.trim()).append(" (exit ").append(code).append(")")
        } catch (e: Exception) {
            sb.append("glibc test FAILED: ").append(e.message)
        }
        status.text = sb.toString()
    }

    private fun installEngine() {
        status.text = "Downloading engine pack..."
        Thread {
            val sb = StringBuilder()
            try {
                val url = java.net.URL("https://github.com/Si4K-Aura/dmc3-port/releases/download/engine-v1/engine-glibc-2.44.zip")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 60000
                val root = File(filesDir, "engine")
                root.deleteRecursively()
                root.mkdirs()
                var files = 0
                java.util.zip.ZipInputStream(conn.inputStream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val out = File(root, entry.name)
                        if (out.canonicalPath.startsWith(root.canonicalPath)) {
                            if (entry.isDirectory) {
                                out.mkdirs()
                            } else {
                                out.parentFile?.mkdirs()
                                out.outputStream().use { zip.copyTo(it) }
                                out.setExecutable(true)
                                files++
                            }
                        }
                        entry = zip.nextEntry
                    }
                }
                val lib = File(root, "lib")
                val pb = ProcessBuilder(
                    File(lib, "ld-linux-aarch64.so.1").absolutePath,
                    "--library-path", lib.absolutePath,
                    File(root, "bin/getconf").absolutePath, "GNU_LIBC_VERSION"
                ).redirectErrorStream(true)
                pb.environment().remove("LD_PRELOAD")
                pb.environment().remove("LD_LIBRARY_PATH")
                val p = pb.start()
                val out = p.inputStream.bufferedReader().readText()
                val code = p.waitFor()
                sb.append("Engine installed: ").append(files).append(" files\n")
                sb.append("glibc: ").append(out.trim()).append(" (exit ").append(code).append(")")
            } catch (e: Exception) {
                sb.append("Install FAILED: ").append(e.message)
            }
            runOnUiThread { status.text = sb.toString() }
        }.start()
    }
}
