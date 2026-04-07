package com.resq

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.button.MaterialButton
import android.widget.TextView
import com.resq.database.DatabaseHelper
import com.resq.utils.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var tilUsername: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var tvRegister: TextView

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)

        // If already logged in, skip to dashboard
        if (sessionManager.isLoggedIn()) {
            startDashboard()
            return
        }

        // Pilih layout berdasarkan lebar window aktual (penting untuk ChromeOS/desktop)
        val windowWidthDp = getWindowWidthDp()
        val layoutRes = if (windowWidthDp >= 600) {
            R.layout.activity_login_sw600dp
        } else {
            R.layout.activity_login
        }
        setContentView(layoutRes)

        initViews()
        setupListeners()
    }

    private fun getWindowWidthDp(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val density = resources.displayMetrics.density
            (metrics.bounds.width() / density).toInt()
        } else {
            @Suppress("DEPRECATION")
            resources.configuration.screenWidthDp
        }
    }

    private fun initViews() {
        tilUsername = findViewById(R.id.tilUsername)
        tilPassword = findViewById(R.id.tilPassword)
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)

        // Make register link text bold using HTML
        tvRegister.text = Html.fromHtml(
            getString(R.string.text_no_account),
            Html.FROM_HTML_MODE_COMPACT
        )
    }

    private fun setupListeners() {
        btnLogin.setOnClickListener {
            performLogin()
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()

        // Validation
        tilUsername.error = null
        tilPassword.error = null

        if (username.isEmpty()) {
            tilUsername.error = "Username tidak boleh kosong"
            return
        }
        if (password.isEmpty()) {
            tilPassword.error = "Password tidak boleh kosong"
            return
        }

        val user = dbHelper.loginUser(username, password)
        if (user != null) {
            sessionManager.saveLogin(user.id, user.name, user.username)
            Toast.makeText(this, "Selamat datang, ${user.name}!", Toast.LENGTH_SHORT).show()
            startDashboard()
        } else {
            tilPassword.error = "Username atau password salah"
            Toast.makeText(this, getString(R.string.error_login_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun startDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
