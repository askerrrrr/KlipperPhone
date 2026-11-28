package com.ackep.klipperphone

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ackep.klipperphone.data.StorageAccess

class MainActivity : ComponentActivity() {
    private var contentReady = false
    private val hideHandler = Handler(Looper.getMainLooper())
    private val hideBars = object : Runnable {
        override fun run() {
            hideSystemBars()
            hideHandler.postDelayed(this, 2_000)
        }
    }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        showContent()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.M until Build.VERSION_CODES.R &&
            StorageAccess.needsRuntimePermission(this)
        ) {
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            showContent()
        }
    }

    private fun showContent() {
        if (contentReady) return
        contentReady = true
        setContent {
            KlipperPhoneApp()
        }
    }

    override fun onResume() {
        super.onResume()
        hideHandler.removeCallbacks(hideBars)
        hideHandler.post(hideBars)
    }

    override fun onPause() {
        hideHandler.removeCallbacks(hideBars)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
