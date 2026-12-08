package com.aurevia.adsapp

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.aurevia.adsapp.databinding.ActivityWelcomeBinding

/**
 * Animated welcome / entry screen.
 * Pure View animation (no external deps) so it stays 60fps and crash-free.
 */
@SuppressLint("CustomSplashScreen")
class WelcomeActivity : AppCompatActivity() {

    private lateinit var b: ActivityWelcomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Start state
        b.logoCard.alpha = 0f
        b.logoCard.scaleX = 0.6f
        b.logoCard.scaleY = 0.6f
        b.logoCard.rotation = -12f
        b.titleText.alpha = 0f
        b.titleText.translationY = 40f
        b.subtitleText.alpha = 0f
        b.subtitleText.translationY = 30f
        b.progressBar.alpha = 0f
        b.glowRing.alpha = 0f
        b.glowRing.scaleX = 0.4f
        b.glowRing.scaleY = 0.4f

        // 1) Glow ring expands
        b.glowRing.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(700)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        // 2) Logo pops in with overshoot
        b.logoCard.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).rotation(0f)
            .setStartDelay(120)
            .setDuration(760)
            .setInterpolator(OvershootInterpolator(1.6f))
            .start()

        // 3) Title slides up
        b.titleText.animate()
            .alpha(1f).translationY(0f)
            .setStartDelay(420)
            .setDuration(560)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        // 4) Subtitle
        b.subtitleText.animate()
            .alpha(1f).translationY(0f)
            .setStartDelay(620)
            .setDuration(520)
            .start()

        // 5) Progress bar
        b.progressBar.animate()
            .alpha(1f)
            .setStartDelay(760)
            .setDuration(400)
            .start()

        // Continuous subtle breathing on the glow
        b.glowRing.animate()
            .scaleX(1.12f).scaleY(1.12f).alpha(0.55f)
            .setStartDelay(900)
            .setDuration(1600)
            .withEndAction {
                b.glowRing.animate()
                    .scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(1600)
                    .withEndAction { pulseLoop() }
                    .start()
            }
            .start()

        handler.postDelayed({ goMain() }, 2400)
    }

    private fun pulseLoop() {
        if (isFinishing || isDestroyed) return
        b.glowRing.animate()
            .scaleX(1.12f).scaleY(1.12f).alpha(0.55f)
            .setDuration(1600)
            .withEndAction {
                if (isFinishing || isDestroyed) return@withEndAction
                b.glowRing.animate()
                    .scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(1600)
                    .withEndAction { pulseLoop() }
                    .start()
            }
            .start()
    }

    private fun goMain() {
        if (navigated || isFinishing) return
        navigated = true
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
