package com.example.smartrailway

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.splashLogo)
        val loadingBar = findViewById<ProgressBar>(R.id.loadingBar)

        // Logo zoom animation
        val scaleX = ObjectAnimator.ofFloat(logo, "scaleX", 0.8f, 1f)
        val scaleY = ObjectAnimator.ofFloat(logo, "scaleY", 0.8f, 1f)

        scaleX.duration = 1200
        scaleY.duration = 1200

        scaleX.start()
        scaleY.start()

        // Loading bar animation
        Thread {
            for (i in 0..100) {
                Thread.sleep(25)

                runOnUiThread {
                    loadingBar.progress = i
                }
            }

            // Open main screen
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()

        }.start()
    }
}