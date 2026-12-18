package com.easyhome.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.easyhome.launcher.apps.AdminSession
import com.easyhome.launcher.databinding.ActivityAdminBinding
import com.easyhome.launcher.ui.requireAdmin

/** Settings menu. Each row opens one section. */
class AdminActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAdminBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireAdmin()) return
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if (Build.VERSION.SDK_INT >= 28) {
            binding.title.isAccessibilityHeading = true
        }
        binding.back.setOnClickListener { finish() }
        binding.homePage.setOnClickListener {
            startActivity(Intent(this, AdminHomeActivity::class.java))
        }
        binding.otherSettings.setOnClickListener {
            startActivity(Intent(this, AdminOtherActivity::class.java))
        }
        binding.leaveAdmin.setOnClickListener {
            AdminSession.leave()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        requireAdmin()
    }
}
