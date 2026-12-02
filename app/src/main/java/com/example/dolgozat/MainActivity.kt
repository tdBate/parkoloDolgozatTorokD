package com.example.dolgozat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                ParkingScreen()
            }
        }
    }
}

@Composable
fun ParkingScreen() {
    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences("parkolas_beallitasok", Context.MODE_PRIVATE)
    }

    var hourlyFee by remember {
        mutableStateOf(preferences.getInt("oradi", 600))
    }

    val db = remember {
        ParkingDatabaseHelper(context.applicationContext)
    }

    var activeParkings by remember {
        mutableStateOf(db.getActiveParkings())
    }

    var history by remember {
        mutableStateOf(db.getHistory())
    }

    var plateInput by remember {
        mutableStateOf("")
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedView by remember {
        mutableStateOf(0)
    }

    var feeInput by remember {
        mutableStateOf(hourlyFee.toString())
    }

    var feeError by remember {
        mutableStateOf<String?>(null)
    }

    fun refresh() {
        activeParkings = db.getActiveParkings()
        history = db.getHistory()
    }

    fun enterCar() {
        val plate = plateInput.trim().uppercase()

        if (plate.isEmpty()) {
            error = "A rendszám nem lehet üres!"
            return
        }

        if (db.isParked(plate)) {
            error = "Ezzel a rendszámmal már parkol autó!"
            return
        }

        if (activeParkings.size >= 10) {
            error = "Teltház van, nem lehet behajtani!"
            return
        }

        db.addParking(plate, System.currentTimeMillis())
        plateInput = ""
        error = null
        refresh()
    }

    fun leaveCar(parking: Parking) {
        val departure = System.currentTimeMillis()
        val hours = calculateHours(parking.arrivalTime, departure)
        val fee = hours * hourlyFee

        db.registerDeparture(parking.id, departure, fee)
        refresh()

        val intent = Intent(context, ReceiptActivity::class.java)
        intent.putExtra("plate", parking.plate)
        intent.putExtra("arrival", parking.arrivalTime)
        intent.putExtra("departure", departure)
        intent.putExtra("fee", fee)
        context.startActivity(intent)
    }

    fun saveFee() {
        val newFee = feeInput.trim().toIntOrNull()

        if (newFee == null || newFee <= 0) {
            feeError = "Csak pozitív egész szám adható meg!"
            return
        }

        hourlyFee = newFee
        feeInput = newFee.toString()
        feeError = null
        preferences.edit()
            .putInt("oradi", newFee)
            .apply()
    }

    val totalRevenue = history.sumOf { it.fee ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Text(
            text = "Parkolóház",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Jelenleg parkoló autók: ${activeParkings.size} / 10",
            style = MaterialTheme.typography.titleMedium
        )

        Text(text = "Óradíj: $hourlyFee Ft/óra")

        Text(text = "Összes bevétel: $totalRevenue Ft")

        TabRow(selectedTabIndex = selectedView) {
            Tab(
                selected = selectedView == 0,
                onClick = { selectedView = 0 },
                text = { Text("Parkolók") }
            )
            Tab(
                selected = selectedView == 1,
                onClick = { selectedView = 1 },
                text = { Text("Előzmények") }
            )
            Tab(
                selected = selectedView == 2,
                onClick = { selectedView = 2 },
                text = { Text("Beállítás") }
            )
        }

        HorizontalDivider()

        when (selectedView) {
            0 -> {
                OutlinedTextField(
                    value = plateInput,
                    onValueChange = { plateInput = it },
                    label = { Text("Rendszám") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (error != null) {
                    Text(
                        text = error ?: "",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = plateInput.isNotBlank(),
                    onClick = { enterCar() }
                ) {
                    Text("Behajtás")
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Keresés rendszám alapján") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                val filtered = activeParkings.filter {
                    it.plate.contains(searchQuery.trim(), ignoreCase = true)
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered) { parking ->
                        ParkingCard(
                            parking = parking,
                            onDeparture = { leaveCar(parking) }
                        )
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history) { parking ->
                        HistoryCard(
                            parking = parking,
                            onDelete = {
                                db.deleteHistory(parking.id)
                                refresh()
                            }
                        )
                    }
                }
            }

            2 -> {
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { feeInput = it },
                    label = { Text("Óradíj (Ft/óra)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (feeError != null) {
                    Text(
                        text = feeError ?: "",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { saveFee() }
                ) {
                    Text("Mentés")
                }

                Text(text = "Az új óradíj a következő távozástól érvényes.")
            }
        }
    }
}

@Composable
fun ParkingCard(
    parking: Parking,
    onDeparture: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(parking.plate)
                Text("Érkezés: ${formatTime(parking.arrivalTime)}")
            }

            Button(onClick = onDeparture) {
                Text("Távozás")
            }
        }
    }
}

@Composable
fun HistoryCard(
    parking: Parking,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(parking.plate)
                Text("Érkezés: ${formatTime(parking.arrivalTime)}")
                Text("Távozás: ${formatTime(parking.departureTime ?: 0L)}")
                Text("Fizetve: ${parking.fee ?: 0} Ft")
            }

            Button(onClick = onDelete) {
                Text("Törlés")
            }
        }
    }
}

fun calculateHours(arrival: Long, departure: Long): Int {
    val hours = ceil((departure - arrival) / 3600000.0).toInt()
    return maxOf(1, hours)
}

fun formatTime(millis: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}
