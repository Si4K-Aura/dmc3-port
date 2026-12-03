package com.dmc3port.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var pathInput: EditText
    private lateinit var result: TextView
    private val prefs by lazy { getSharedPreferences("dmc3", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply { text = "DMC3 Port"; textSize = 28f }
        pathInput = EditText(this).apply {
            hint = "/storage/emulated/0/Download/DMC3"
            setText(prefs.getString("game_dir", ""))
        }
        val scan = Button(this).apply { text = "Scan game folder" }
        result = TextView(this).apply { textSize = 16f }
        scan.setOnClickListener { onScanClicked() }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(title)
            addView(pathInput)
            addView(scan)
            addView(result)
        }
        setContentView(ScrollView(this).apply { addView(layout) })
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
            result.text = "Storage permission denied"
        }
    }

    private fun scanFolder() {
        val path = pathInput.text.toString().trim()
        val dir = File(path)
        if (path.isEmpty() || !dir.isDirectory) {
            result.text = "Folder not found: " + path
            return
        }
        prefs.edit().putString("game_dir", path).apply()
        val exes = dir.listFiles { f -> f.isFile && f.name.endsWith(".exe", ignoreCase = true) }
            ?.map { it.name }?.sorted() ?: emptyList()
        result.text = if (exes.isEmpty()) {
            "Folder OK but no .exe found (or it cannot be read)"
        } else {
            "Found:\n" + exes.joinToString("\n")
        }
    }
}
