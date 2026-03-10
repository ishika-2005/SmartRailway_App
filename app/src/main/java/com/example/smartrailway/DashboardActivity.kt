package com.example.smartrailway

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class DashboardActivity : AppCompatActivity() {

    // Realtime Database
    private lateinit var database: DatabaseReference

    // Firestore
    private lateinit var firestore: FirebaseFirestore
    private var firestoreListener: ListenerRegistration? = null

    // Views
    private lateinit var gateStatus: TextView
    private lateinit var openButton: Button
    private lateinit var closeButton: Button
    private lateinit var manualModeSwitch: Switch
    private lateinit var manualButtonsLayout: LinearLayout
    private lateinit var modeDescription: TextView
    private lateinit var modeBanner: LinearLayout
    private lateinit var bannerText: TextView
    private lateinit var bannerDot: View
    private lateinit var trainApproach: TextView
    private lateinit var trainSchedule: TextView
    private lateinit var rfidValue: TextView
    private lateinit var locationText: TextView

    private var isUpdatingSwitch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        // Initialize Firebase
        database  = FirebaseDatabase.getInstance().reference
        firestore = FirebaseFirestore.getInstance()

        // Find all views
        gateStatus          = findViewById(R.id.gateStatus)
        openButton          = findViewById(R.id.openButton)
        closeButton         = findViewById(R.id.closeButton)
        manualModeSwitch    = findViewById(R.id.manualModeSwitch)
        manualButtonsLayout = findViewById(R.id.manualButtonsLayout)
        modeDescription     = findViewById(R.id.modeDescription)
        modeBanner          = findViewById(R.id.modeBanner)
        bannerText          = findViewById(R.id.bannerText)
        bannerDot           = findViewById(R.id.bannerDot)
        trainApproach       = findViewById(R.id.trainApproach)
        trainSchedule       = findViewById(R.id.trainSchedule)
        rfidValue           = findViewById(R.id.rfidValue)
        locationText        = findViewById(R.id.locationText)

        // Listen to Realtime Database - gate status
        database.child("current_gate_status")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val status = snapshot.getValue(String::class.java) ?: "Unknown"
                    runOnUiThread {
                        gateStatus.text = status
                        if (status == "OPEN") {
                            gateStatus.setTextColor(Color.parseColor("#4CAF50"))
                        } else {
                            gateStatus.setTextColor(Color.parseColor("#E53935"))
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        // Listen to manual_mode from Realtime Database
        database.child("manual_mode")
            .addValueEventListener(object : ValueEventListener {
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

        // Toggle switch listener
        manualModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (!isUpdatingSwitch) {
                setManualMode(isChecked)
                database.child("manual_mode").setValue(if (isChecked) 1 else 0)
            }
        }

        // OPEN button
        openButton.setOnClickListener {
            database.child("current_gate_status").setValue("OPEN")
            database.child("gate_status").setValue("OPEN")
        }

        // CLOSE button
        closeButton.setOnClickListener {
            database.child("current_gate_status").setValue("CLOSED")
            database.child("gate_status").setValue("CLOSED")
        }

        // Start Firestore listener
        listenToFirestore()
    }

    // ─── Firestore Listener ──────────────────────────────────────────────────────
    private fun listenToFirestore() {
        firestoreListener = firestore
            .collection("realtime_status")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                if (snapshots != null) {

                    // Get most recently updated document
                    val latestDoc = snapshots.documents
                        .sortedByDescending { it.getTimestamp("timestamp") }
                        .firstOrNull()

                    if (latestDoc != null) {
                        val status    = latestDoc.getString("status") ?: "Unknown"
                        val trainName = latestDoc.get("current_train")
                            ?.let { it as? Map<*, *> }
                            ?.get("train_name")?.toString() ?: "---"
                        val trainNo   = latestDoc.get("current_train")
                            ?.let { it as? Map<*, *> }
                            ?.get("train_no")?.toString() ?: "---"
                        val platform  = latestDoc.get("current_train")
                            ?.let { it as? Map<*, *> }
                            ?.get("platform")?.toString() ?: "---"
                        val stationId = latestDoc.getString("station_id") ?: "---"

                        runOnUiThread {
                            // Update train info cards
                            trainApproach.text = "🚂 $trainName"
                            trainSchedule.text = "Platform: $platform"
                            rfidValue.text     = "Train #$trainNo"
                            locationText.text  = stationId
                        }
                    }
                }
            }
    }

    // ─── Manual Mode UI ──────────────────────────────────────────────────────────
    private fun setManualMode(isManual: Boolean) {
        if (isManual) {
            manualButtonsLayout.visibility = View.VISIBLE
            modeDescription.text = "Currently: MANUAL ⚠"
            modeDescription.setTextColor(Color.parseColor("#C8922A"))
            modeBanner.setBackgroundColor(Color.parseColor("#3A2000"))
            bannerText.text = "MANUAL OVERRIDE ACTIVE"
            bannerText.setTextColor(Color.parseColor("#C8922A"))
            bannerDot.setBackgroundColor(Color.parseColor("#C8922A"))
        } else {
            manualButtonsLayout.visibility = View.GONE
            modeDescription.text = "Currently: AUTOMATIC"
            modeDescription.setTextColor(Color.parseColor("#999999"))
            modeBanner.setBackgroundColor(Color.parseColor("#1B3A1B"))
            bannerText.text = "SYSTEM RUNNING IN AUTOMATIC MODE"
            bannerText.setTextColor(Color.parseColor("#4CAF50"))
            bannerDot.setBackgroundColor(Color.parseColor("#4CAF50"))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        firestoreListener?.remove()
    }
}