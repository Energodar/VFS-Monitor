package com.energodar.vfsmonitor

import android.app.Activity
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.Base64
import java.util.Properties
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.mail.Session

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("vfs_mail_settings", MODE_PRIVATE) }
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        emailInput = EditText(this).apply {
            hint = "Полный адрес Mail.ru"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            isSingleLine = true
            setText(prefs.getString("email", ""))
        }

        passwordInput = EditText(this).apply {
            hint = "Пароль для внешнего приложения"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            isSingleLine = true
        }

        statusText = TextView(this).apply {
            text = "Введите адрес Mail.ru и пароль для внешнего приложения. Основной пароль от почты не используйте."
            textSize = 14f
            setPadding(0, 12, 0, 12)
        }

        val title = TextView(this).apply {
            text = "VFS Monitor"
            textSize = 28f
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Подключение почты"
            textSize = 20f
            setPadding(0, 24, 0, 8)
        }

        val saveButton = Button(this).apply {
            text = "Сохранить настройки"
            setOnClickListener { saveSettings() }
        }

        val testButton = Button(this).apply {
            text = "Проверить соединение"
            setOnClickListener { testConnection() }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            addView(title, matchWrap())
            addView(subtitle, matchWrap())
            addView(TextView(this@MainActivity).apply {
                text = "Адрес электронной почты"
                textSize = 14f
            }, matchWrap())
            addView(emailInput, matchWrap())
            addView(TextView(this@MainActivity).apply {
                text = "Пароль Mail.ru для внешнего приложения"
                textSize = 14f
            }, matchWrap())
            addView(passwordInput, matchWrap())
            addView(saveButton, matchWrap())
            addView(testButton, matchWrap())
            addView(statusText, matchWrap())
            addView(TextView(this@MainActivity).apply {
                text = "Параметры IMAP: imap.mail.ru · порт 993 · SSL/TLS. Пароль хранится на телефоне в зашифрованном виде. Приложение не отправляет его на сторонние серверы."
                textSize = 12f
                setPadding(0, 16, 0, 0)
            }, matchWrap())
        }

        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun matchWrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun saveSettings() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (!email.contains("@") || !email.substringAfter("@").contains(".")) {
            statusText.text = "Проверь адрес электронной почты."
            return
        }
        if (password.isBlank()) {
            statusText.text = "Введи пароль для внешнего приложения Mail.ru."
            return
        }
        try {
            val encrypted = encrypt(password.toByteArray(StandardCharsets.UTF_8))
            prefs.edit()
                .putString("email", email)
                .putString("password_blob", Base64.getEncoder().encodeToString(encrypted))
                .apply()
            passwordInput.text.clear()
            statusText.text = "Настройки сохранены на этом телефоне в зашифрованном виде."
        } catch (e: Exception) {
            statusText.text = "Не удалось безопасно сохранить пароль: ${e.javaClass.simpleName}"
        }
    }

    private fun testConnection() {
        val email = emailInput.text.toString().trim()
        val typedPassword = passwordInput.text.toString()
        if (!email.contains("@")) {
            statusText.text = "Сначала введи адрес электронной почты."
            return
        }

        val password = if (typedPassword.isNotBlank()) {
            typedPassword
        } else {
            try {
                val blob = prefs.getString("password_blob", null)
                    ?: throw IllegalStateException("Сначала сохрани пароль.")
                String(decrypt(Base64.getDecoder().decode(blob)), StandardCharsets.UTF_8)
            } catch (e: Exception) {
                statusText.text = e.message ?: "Не удалось прочитать сохранённый пароль."
                return
            }
        }

        statusText.text = "Проверяю защищённое соединение с Mail.ru…"
        executor.execute {
            val result = try {
                val properties = Properties().apply {
                    put("mail.store.protocol", "imaps")
                    put("mail.imaps.host", "imap.mail.ru")
                    put("mail.imaps.port", "993")
                    put("mail.imaps.ssl.enable", "true")
                    put("mail.imaps.connectiontimeout", "15000")
                    put("mail.imaps.timeout", "15000")
                    put("mail.imaps.writetimeout", "15000")
                }
                val session = Session.getInstance(properties)
                val store = session.getStore("imaps")
                try {
                    store.connect("imap.mail.ru", 993, email, password)
                    "Соединение успешно! Mail.ru принял данные для входа."
                } finally {
                    if (store.isConnected) store.close()
                }
            } catch (e: Exception) {
                var root: Throwable = e
                while (root.cause != null) {
                    root = root.cause!!
                }
                "Не удалось подключиться. Проверь адрес, пароль приложения и доступ IMAP. Подробность: ${root.javaClass.simpleName}"
            }
            runOnUiThread {
                statusText.text = result
                passwordInput.text.clear()
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plainText: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plainText)
        return cipher.iv + encrypted
    }

    private fun decrypt(blob: ByteArray): ByteArray {
        require(blob.size > GCM_IV_LENGTH) { "Некорректные сохранённые данные." }
        val iv = blob.copyOfRange(0, GCM_IV_LENGTH)
        val encrypted = blob.copyOfRange(GCM_IV_LENGTH, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val KEY_ALIAS = "vfs_monitor_mail_key"
        private const val GCM_IV_LENGTH = 12
    }
}
