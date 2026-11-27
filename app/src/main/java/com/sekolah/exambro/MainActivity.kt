package com.sekolah.exambro

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webViewExam: WebView
    private lateinit var layoutError: LinearLayout
    private lateinit var btnRetry: Button
    private lateinit var btnExitPengawas: Button

    // Alamat IP Server Ujian Lokal sesuai nama artifact Anda
    private val serverUrl = "http://192.168.0.199"
    // PIN Pengawas untuk keluar dari aplikasi
    private val pinPengawas = "1234"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mencegah layar mati otomatis & mencegah screenshot/screen record saat ujian
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_main)

        // Inisialisasi komponen sesuai ID pada activity_main.xml
        webViewExam = findViewById(R.id.webViewExam)
        layoutError = findViewById(R.id.layoutError)
        btnRetry = findViewById(R.id.btnRetry)
        btnExitPengawas = findViewById(R.id.btnExitPengawas)

        setupWebView()
        setupListeners()
        setupBackButton()

        // Muat halaman server ujian
        loadExamUrl()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings: WebSettings = webViewExam.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.cacheMode = WebSettings.LOAD_NO_CACHE

        webViewExam.webChromeClient = WebChromeClient()
        webViewExam.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                // Tampilkan WebView jika halaman berhasil dimuat
                if (layoutError.visibility != View.VISIBLE) {
                    webViewExam.visibility = View.VISIBLE
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                // Hanya tampilkan layar error jika halaman utama (main frame) gagal dimuat
                if (request?.isForMainFrame == true) {
                    showErrorLayout()
                }
            }
        }
    }

    private fun setupListeners() {
        // Tombol Hubungkan Ulang saat koneksi terputus
        btnRetry.setOnClickListener {
            layoutError.visibility = View.GONE
            webViewExam.visibility = View.VISIBLE
            loadExamUrl()
        }

        // Tombol Keluar khusus Pengawas (meminta PIN)
        btnExitPengawas.setOnClickListener {
            showExitDialog()
        }
    }

    private fun setupBackButton() {
        // Blokir tombol Back bawaan HP agar peserta tidak keluar sembarangan
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webViewExam.canGoBack()) {
                    webViewExam.goBack()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Gunakan tombol Keluar (PIN Pengawas) untuk mengakhiri sesi.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    private fun loadExamUrl() {
        webViewExam.loadUrl(serverUrl)
    }

    private fun showErrorLayout() {
        webViewExam.visibility = View.GONE
        layoutError.visibility = View.VISIBLE
    }

    private fun showExitDialog() {
        val inputPin = EditText(this).apply {
            hint = "Masukkan PIN Pengawas"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Keluar")
            .setMessage("Masukkan PIN Pengawas untuk keluar dari ExamBro CBT:")
            .setView(inputPin)
            .setPositiveButton("Keluar") { _, _ ->
                if (inputPin.text.toString() == pinPengawas) {
                    try {
                        stopLockTask()
                    } catch (_: Exception) {
                    }
                    finishAndRemoveTask()
                } else {
                    Toast.makeText(this, "PIN Pengawas salah!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        // Mengaktifkan mode Screen Pinning / Lock Task secara aman
        try {
            startLockTask()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
