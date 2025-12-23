package com.example.hpaketki

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import android.widget.RadioGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.bottomnavigation.BottomNavigationView

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeUtils.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Настройка Toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        // Настройка BottomNavigation
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_settings
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_notes -> {
                    finish() // Закрываем настройки и возвращаемся к заметкам
                    true
                }
                R.id.nav_settings -> {
                    // Уже на экране настроек
                    true
                }
                else -> false
            }
        }

        // Настройка выбора темы
        val group: RadioGroup = findViewById(R.id.radioGroupTheme)
        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        when (prefs.getString("app_theme", "system")) {
            "light" -> group.check(R.id.radioLight)
            "dark" -> group.check(R.id.radioDark)
            else -> group.check(R.id.radioSystem)
        }

        group.setOnCheckedChangeListener { _, checkedId ->
            val value = when (checkedId) {
                R.id.radioLight -> "light"
                R.id.radioDark -> "dark"
                else -> "system"
            }
            prefs.edit().putString("app_theme", value).apply()
            ThemeUtils.applyTheme(this)
            recreate()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}

object ThemeUtils {
    fun applyTheme(context: Context) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        // если ранее было сохранено "nefor", переводим на "light"
        val saved = prefs.getString("app_theme", "system").let { if (it == "nefor") "light" else it }
        val mode = when (saved) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO  // Всегда светлая, даже если система темная
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES  // Всегда темная, даже если система светлая
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM  // Следует системной теме
        }
        AppCompatDelegate.setDefaultNightMode(mode)
        // Применяем локально для текущей активности, если это Activity
        if (context is AppCompatActivity) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }
    
    fun applyTheme(context: Context, theme: String?) {
        val mode = when (theme) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
        if (context is AppCompatActivity) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }
}


