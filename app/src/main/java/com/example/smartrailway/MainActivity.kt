package com.example.smartrailway

import androidx.appcompat.app.AppCompatActivity
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.cardview.widget.CardView
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference

    // UI References
    private lateinit var statusValue: TextView
    private lateinit var trainETA: TextView
    private lateinit var trainNumber: TextView
    private lateinit var rfidValue: TextView
    private lateinit var announcementStatus: TextView
    private lateinit var gateCard: CardView
    private lateinit var btnOpen: Button
    private lateinit var btnClose: Button
    private lateinit var pulseDot: View
    private lateinit var liveIndicator: TextView
    private lateinit var locationText: TextView

    // Manual mode UI
    private lateinit var manualModeSwitch: Switch
    private lateinit var manualButtonsLayout: LinearLayout
    private lateinit var modeDescription: TextView
    private lateinit var modeBanner: LinearLayout
    private lateinit var bannerText: TextView
    private lateinit var bannerDot: View

    // Pulse animation
    private var pulseAnimator: ValueAnimator? = null

    // Flag to prevent listener loop
    private var isUpdatingSwitch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        database = FirebaseDatabase.getInstance().reference

        bindViews()
        startPulseAnimation()
        listenToFirebase()
    }

    private fun bindViews() {
        statusValue        = findViewById(R.id.statusValue)
        trainETA           = findViewById(R.id.trainETA)
        trainNumber        = findViewById(R.id.trainNumber)
        rfidValue          = findViewById(R.id.rfidValue)
        announcementStatus = findViewById(R.id.announcementStatus)
        gateCard           = findViewById(R.id.gateCard)
        btnOpen            = findViewById(R.id.btnOpen)
        btnClose           = findViewById(R.id.btnClose)
        pulseDot           = findViewById(R.id.pulseDot)
        liveIndicator      = findViewById(R.id.liveIndicator)
        locationText       = findViewById(R.id.locationText)
        manualModeSwitch   = findViewById(R.id.manualModeSwitch)
        manualButtonsLayout = findViewById(R.id.manualButtonsLayout)
        modeDescription    = findViewById(R.id.modeDescription)
        modeBanner         = findViewById(R.id.modeBanner)
        bannerText         = findViewById(R.id.bannerText)
        bannerDot          = findViewById(R.id.bannerDot)

        val dotShape = android.graphics.drawable.GradientDrawable()
        dotShape.shape = android.graphics.drawable.GradientDrawable.OVAL
        dotShape.setColor(Color.parseColor("#C8922A"))
        pulseDot.background = dotShape

        // OPEN button
        btnOpen.setOnClickListener {
            database.child("gate_status").child("status").setValue("OPEN")
            animateButtonPress(btnOpen)
        }

        // CLOSE button
        btnClose.setOnClickListener {
            database.child("gate_status").child("status").setValue("CLOSED")
            animateButtonPress(btnClose)
        }

        // Manual mode toggle
        manualModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingSwitch) {
                if (isChecked) {
                    setManualMode(true)
                    database.child("manual_mode").setValue(1)
                } else {
                    setManualMode(false)
                    database.child("manual_mode").setValue(0)
                }
            }
        }
    }

    // ─── Manual Mode UI Update ───────────────────────────────────────────────────
    private fun setManualMode(isManual: Boolean) {
        if (isManual) {
            // Show OPEN/CLOSE buttons
            manualButtonsLayout.visibility = View.VISIBLE
            // Update description
            modeDescription.text = "Currently: MANUAL ⚠"
            modeDescription.setTextColor(Color.parseColor("#C8922A"))
            // Update banner to orange
            modeBanner.setBackgroundColor(Color.parseColor("#3A2000"))
            bannerText.text = "MANUAL OVERRIDE ACTIVE"
            bannerText.setTextColor(Color.parseColor("#C8922A"))
            bannerDot.setBackgroundColor(Color.parseColor("#C8922A"))
        } else {
            // Hide OPEN/CLOSE buttons
            manualButtonsLayout.visibility = View.GONE
            // Update description
            modeDescription.text = "Currently: AUTOMATIC"
            modeDescription.setTextColor(Color.parseColor("#999999"))
            // Update banner to green
            modeBanner.setBackgroundColor(Color.parseColor("#1B3A1B"))
            bannerText.text = "SYSTEM RUNNING IN AUTOMATIC MODE"
            bannerText.setTextColor(Color.parseColor("#4CAF50"))
            bannerDot.setBackgroundColor(Color.parseColor("#4CAF50"))
        }
    }

    // ─── Firebase Real-time Listener ─────────────────────────────────────────────
    private fun listenToFirebase() {

        // Listen to gate status
        database.child("gate_status").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status       = snapshot.child("status").getValue(String::class.java) ?: "---"
                val eta          = snapshot.child("next_train_eta").getValue(String::class.java) ?: "--:--"
                val trainNo      = snapshot.child("train_number").getValue(String::class.java) ?: "---"
                val rfid         = snapshot.child("last_rfid").getValue(String::class.java) ?: "---"
                val announcement = snapshot.child("announcement").getValue(String::class.java) ?: "IDLE"
                val location     = snapshot.child("station_name").getValue(String::class.java) ?: "Station Name"

                runOnUiThread {
                    updateUI(status, eta, trainNo, rfid, announcement, location)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                runOnUiThread {
                    statusValue.text = "CONNECTION ERROR"
                    statusValue.setTextColor(Color.parseColor("#FF4444"))
                }
            }
        })

        // Listen to manual_mode changes from Firebase / Raspberry Pi
        database.child("manual_mode").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val mode = snapshot.getValue(Int::class.java) ?: 0
                runOnUiThread {
                    isUpdatingSwitch = true
                    manualModeSwitch.isChecked = mode == 1
                    setManualMode(mode == 1)
                    isUpdatingSwitch = false
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    // ─── UI Update ───────────────────────────────────────────────────────────────
    private fun updateUI(
        status: String,
        eta: String,
        trainNo: String,
        rfid: String,
        announcement: String,
        location: String
    ) {
        val (bgColor, textColor) = when (status.uppercase()) {
            "OPEN"            -> Pair("#1A3A2A", "#4CAF50")
            "CLOSE", "CLOSED" -> Pair("#3A1A1A", "#E53935")
            else              -> Pair("#1A2A3A", "#FFB800")
        }

        animateCardColor(gateCard, Color.parseColor(bgColor))
        animateTextChange(statusValue, status.uppercase(), Color.parseColor(textColor))
        animateTextChange(trainETA, "ETA: $eta", Color.parseColor("#1B1B1B"))
        animateTextChange(trainNumber, "Train #$trainNo", Color.parseColor("#C8922A"))
        animateTextChange(rfidValue, rfid, Color.parseColor("#C8922A"))
        animateTextChange(announcementStatus, announcement, Color.parseColor("#1B1B1B"))
        locationText.text = "$location"
    }

    // ─── Animations ──────────────────────────────────────────────────────────────
    private fun animateTextChange(view: TextView, newText: String, newColor: Int) {
        view.animate().alpha(0f).setDuration(150).withEndAction {
            view.text = newText
            view.setTextColor(newColor)
            view.animate().alpha(1f).setDuration(250).start()
        }.start()
    }

    private fun animateCardColor(card: CardView, targetColor: Int) {
        val colorAnim = ValueAnimator.ofArgb(card.cardBackgroundColor.defaultColor, targetColor)
        colorAnim.duration = 400
        colorAnim.interpolator = AccelerateDecelerateInterpolator()
        colorAnim.addUpdateListener { card.setCardBackgroundColor(it.animatedValue as Int) }
        colorAnim.start()
    }

    private fun animateButtonPress(btn: Button) {
        AnimatorSet().apply {
            playSequentially(
                ObjectAnimator.ofFloat(btn, "scaleX", 1f, 0.92f).setDuration(80),
                ObjectAnimator.ofFloat(btn, "scaleX", 0.92f, 1f).setDuration(120),
            )
            start()
        }
        AnimatorSet().apply {
            playSequentially(
                ObjectAnimator.ofFloat(btn, "scaleY", 1f, 0.92f).setDuration(80),
                ObjectAnimator.ofFloat(btn, "scaleY", 0.92f, 1f).setDuration(120),
            )
            start()
        }
    }

    private fun startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0.4f, 1f).apply {
            duration = 900
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { pulseDot.alpha = it.animatedValue as Float }
            start()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        pulseAnimator?.cancel()
    }
}