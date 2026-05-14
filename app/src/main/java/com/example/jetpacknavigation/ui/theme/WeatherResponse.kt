package com.example.jetpacknavigation.ui.theme



data class WeatherResponse(
    val location: Location,
    val current: Current
)

data class Location(
    val name: String,
    val country: String,
    val localtime: String
)

data class Current(
    val temp_c: Double,
    val condition: Condition,
    val wind_kph: Double,
    val humidity: Int,
    val feelslike_c: Double,   // ← add this
    val vis_km: Double,        // ← add this
    val uv: Double,            // ← add this
    val pressure_mb: Double    // ← add this
)

data class Condition(
    val text: String,
    val icon: String
)