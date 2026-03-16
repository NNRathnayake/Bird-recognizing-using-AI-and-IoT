package com.example.birdy

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class DashboardActivity : AppCompatActivity() {

    private lateinit var foodText: TextView
    private lateinit var birdText: TextView
    private lateinit var soilText: TextView
    private lateinit var tempText: TextView
    private lateinit var humidityText: TextView

    // Classic Firebase Realtime Database reference (no ktx)
    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        foodText = findViewById(R.id.foodText)
        birdText = findViewById(R.id.birdText)
        soilText = findViewById(R.id.soilText)
        tempText = findViewById(R.id.tempText)
        humidityText = findViewById(R.id.humidityText)

        // Initialize database reference
        database = FirebaseDatabase.getInstance().getReference("sensorData")

        listenToFirebase()
    }

    private fun listenToFirebase() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                foodText.text = snapshot.child("Food").getValue(String::class.java)
                birdText.text = snapshot.child("bird").getValue(String::class.java)
                soilText.text = snapshot.child("soil").getValue(String::class.java)

                val temp = snapshot.child("temperature").getValue(Double::class.java)
                tempText.text = if (temp != null) "$temp °C" else "N/A"

                val humidity = snapshot.child("humidity").getValue(Double::class.java)
                humidityText.text = if (humidity != null) "$humidity %" else "N/A"
            }

            override fun onCancelled(error: DatabaseError) {
                // Handle error
            }
        })
    }
}
