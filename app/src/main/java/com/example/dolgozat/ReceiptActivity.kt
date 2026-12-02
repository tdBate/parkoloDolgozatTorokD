package com.example.dolgozat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val plate = intent.getStringExtra("plate") ?: ""
        val arrival = intent.getLongExtra("arrival", 0L)
        val departure = intent.getLongExtra("departure", 0L)
        val fee = intent.getIntExtra("fee", 0)

        setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Fizetési bizonylat",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Spacer(Modifier.height(20.dp))

                    Text(text = "Rendszám: $plate")
                    Text(text = "Érkezés: ${formatDateTime(arrival)}")
                    Text(text = "Távozás: ${formatDateTime(departure)}")
                    Text(text = "Parkolási idő: ${formatDuration(arrival, departure)}")
                    Text(text = "Fizetendő összeg: $fee Ft")

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = {
                            finish()
                        }
                    ) {
                        Text("Vissza a parkolóhoz")
                    }
                }
            }
        }
    }
}

fun formatDateTime(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy.MM.dd. HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}

fun formatDuration(arrival: Long, departure: Long): String {
    val totalMinutes = ((departure - arrival) / 60000).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "$hours óra $minutes perc" else "$minutes perc"
}
