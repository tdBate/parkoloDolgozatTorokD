package com.example.dolgozat

data class Parking(
    var id: Int,
    var plate: String,
    var arrivalTime: Long,
    var departureTime: Long?,
    var fee: Int?
)
