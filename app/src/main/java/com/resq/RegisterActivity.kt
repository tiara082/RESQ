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
import com.resq.model.User

class RegisterActivity : AppCompatActivity() {

    private lateinit var tilName: TextInputLayout
    private lateinit var tilUsername: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var tilConfirmPassword: TextInputLayout

    private lateinit var etName: TextInputEditText
    private lateinit var etUsername: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText

    private lateinit var btnRegister: MaterialButton
    private lateinit var tvLogin: TextView

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pilih layout berdasarkan lebar window aktual (penting untuk ChromeOS/desktop)
        val windowWidthDp = getWindowWidthDp()
        val layoutRes = if (windowWidthDp >= 600) {
            R.layout.activity_register_sw600dp
        } else {
            R.layout.activity_register
        }
        setContentView(layoutRes)

        dbHelper = DatabaseHelper(this)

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
        tilName = findViewById(R.id.tilName)
        tilUsername = findViewById(R.id.tilUsername)
        tilPassword = findViewById(R.id.tilPassword)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)

        etName = findViewById(R.id.etName)
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)

        tvLogin.text = Html.fromHtml(
            getString(R.string.text_has_account),
            Html.FROM_HTML_MODE_COMPACT
        )
    }

    private fun setupListeners() {
        btnRegister.setOnClickListener {
            performRegister()
        }

        tvLogin.setOnClickListener {
            finish() // Go back to Login
        }
    }

    private fun performRegister() {
        val name = etName.text.toString().trim()
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val confirmPassword = etConfirmPassword.text.toString().trim()

        // Clear errors
        tilName.error = null
        tilUsername.error = null
        tilPassword.error = null
        tilConfirmPassword.error = null

        // Validation
        if (name.isEmpty()) {
            tilName.error = "Nama tidak boleh kosong"
            return
        }
        if (name.length < 3) {
            tilName.error = "Nama minimal 3 karakter"
            return
        }
        if (username.isEmpty()) {
            tilUsername.error = "Username tidak boleh kosong"
            return
        }
        if (username.length < 4) {
            tilUsername.error = "Username minimal 4 karakter"
            return
        }
        if (password.isEmpty()) {
            tilPassword.error = "Password tidak boleh kosong"
            return
        }
        if (password.length < 6) {
            tilPassword.error = "Password minimal 6 karakter"
            return
        }
        if (password != confirmPassword) {
            tilConfirmPassword.error = getString(R.string.error_password_mismatch)
            return
        }

        val success = dbHelper.registerUser(User(name = name, username = username, password = password))

        if (success) {
            Toast.makeText(this, getString(R.string.success_register), Toast.LENGTH_LONG).show()
            // Navigate back to Login
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(intent)
            finish()
        } else {
            tilUsername.error = getString(R.string.error_username_exists)
        }
    }
}
