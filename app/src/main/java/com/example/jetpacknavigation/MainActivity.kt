package com.example.jetpacknavigation.ui.theme

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.jetpacknavigation.R
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ─────────────────────────────────────────────────────────────────────────────
// App-level state held in a simple object (no ViewModel needed for this scope)
// ─────────────────────────────────────────────────────────────────────────────

object AppState {
    // Persisted first-launch date for "days active"
    private const val PREF_FIRST_LAUNCH = "first_launch"

    var darkMode = mutableStateOf(true)

    // Map of city name → cached WeatherResponse
    val favoriteCities = mutableStateMapOf<String, WeatherResponse>()

    var totalSearches = mutableStateOf(0)
        private set

    fun incrementSearches() {
        totalSearches.value++
    }

    fun daysActive(context: Context): Int {
        val prefs = context.getSharedPreferences("skysync", Context.MODE_PRIVATE)
        val stored = prefs.getString(PREF_FIRST_LAUNCH, null)
        return if (stored == null) {
            prefs.edit().putString(PREF_FIRST_LAUNCH, LocalDate.now().toString()).apply()
            1
        } else {
            val first = LocalDate.parse(stored)
            (LocalDate.now().toEpochDay() - first.toEpochDay() + 1).toInt()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Activity
// ─────────────────────────────────────────────────────────────────────────────

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JetpackNavigationTheme {
                JetpackNavigationApp()
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Navigation destinations
// ─────────────────────────────────────────────────────────────────────────────

enum class AppDestinations(val label: String, val icon: Int) {
    HOME("Weather", R.drawable.ic_home),
    FAVORITES("Favorites", R.drawable.ic_favorite),
    PROFILE("Profile", R.drawable.ic_account_box)
}

// ─────────────────────────────────────────────────────────────────────────────
// App shell
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun JetpackNavigationApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }

    // When tapping a city in Favorites, switch tab and pre-fill the city
    var pendingCityFromFav by remember { mutableStateOf<String?>(null) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            painter = painterResource(it.icon),
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        when (currentDestination) {
            AppDestinations.HOME ->
                WeatherScreen(
                    initialCity = pendingCityFromFav,
                    onInitialCityConsumed = { pendingCityFromFav = null }
                )
            AppDestinations.FAVORITES ->
                FavoritesScreen(
                    onCityTapped = { city ->
                        pendingCityFromFav = city
                        currentDestination = AppDestinations.HOME
                    }
                )
            AppDestinations.PROFILE -> ProfileScreen()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Gradient helper
// ─────────────────────────────────────────────────────────────────────────────

fun getWeatherGradient(conditionText: String, dark: Boolean): List<Color> {
    val cond = conditionText.lowercase()
    return if (dark) {
        when {
            cond.contains("sunny") || cond.contains("clear") ->
                listOf(Color(0xFFB45309), Color(0xFF92400E), Color(0xFF78350F))
            cond.contains("cloud") ->
                listOf(Color(0xFF374151), Color(0xFF1F2937))
            cond.contains("rain") || cond.contains("drizzle") ->
                listOf(Color(0xFF1E3A5F), Color(0xFF0F1F3D))
            cond.contains("snow") ->
                listOf(Color(0xFF334155), Color(0xFF1E293B))
            cond.contains("thunder") || cond.contains("storm") ->
                listOf(Color(0xFF1C1917), Color(0xFF0C0A09))
            cond.contains("fog") || cond.contains("mist") ->
                listOf(Color(0xFF374151), Color(0xFF1F2937))
            else ->
                listOf(Color(0xFF1E3A5F), Color(0xFF0F2027), Color(0xFF0F1F3D))
        }
    } else {
        when {
            cond.contains("sunny") || cond.contains("clear") ->
                listOf(Color(0xFFFF8C00), Color(0xFFFF6B35), Color(0xFFFF4500))
            cond.contains("cloud") ->
                listOf(Color(0xFF636FA4), Color(0xFFE8CBC0))
            cond.contains("rain") || cond.contains("drizzle") ->
                listOf(Color(0xFF373B44), Color(0xFF4286f4))
            cond.contains("snow") ->
                listOf(Color(0xFFE0EAFC), Color(0xFFCFDEF3))
            cond.contains("thunder") || cond.contains("storm") ->
                listOf(Color(0xFF232526), Color(0xFF414345))
            cond.contains("fog") || cond.contains("mist") ->
                listOf(Color(0xFF757F9A), Color(0xFFD7DDE8))
            else ->
                listOf(Color(0xFF4facfe), Color(0xFF00c6ff), Color(0xFF0078ff))
        }
    }
}

// Default gradient when no weather data
fun defaultGradient(dark: Boolean) = if (dark)
    listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
else
    listOf(Color(0xFF4facfe), Color(0xFF00c6ff), Color(0xFF0078ff))

// ─────────────────────────────────────────────────────────────────────────────
// Weather Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun WeatherScreen(
    initialCity: String? = null,
    onInitialCityConsumed: () -> Unit = {}
) {
    val darkMode by AppState.darkMode

    var city by remember { mutableStateOf("") }
    var weatherData by remember { mutableStateOf<WeatherResponse?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    // When navigating from Favorites, auto-load that city
    LaunchedEffect(initialCity) {
        if (!initialCity.isNullOrBlank()) {
            // Check if we already have it cached
            val cached = AppState.favoriteCities[initialCity]
            if (cached != null) {
                city = initialCity
                weatherData = cached
            } else {
                city = initialCity
                try {
                    loading = true
                    error = ""
                    weatherData = RetrofitInstance.api.getWeather(
                        apiKey = "46243f96e78741efbe690228261205",
                        city = initialCity
                    )
                } catch (e: Exception) {
                    error = "Could not load ${initialCity}."
                } finally {
                    loading = false
                }
            }
            onInitialCityConsumed()
        }
    }

    val isFav = weatherData?.location?.name?.let {
        AppState.favoriteCities.containsKey(it)
    } ?: false

    val gradient = weatherData?.current?.condition?.text?.let {
        getWeatherGradient(it, darkMode)
    } ?: defaultGradient(darkMode)

    val textColor = Color.White
    val subTextColor = Color.White.copy(alpha = 0.65f)
    val cardBg = Color.White.copy(alpha = if (darkMode) 0.08f else 0.18f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradient))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))

            // Title row + dark mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("SkySync", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = textColor, letterSpacing = 2.sp)
                    Text("Real-time weather", fontSize = 12.sp, color = subTextColor)
                }
                // Dark mode toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .clickable { AppState.darkMode.value = !darkMode }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(if (darkMode) "🌙 Dark" else "☀️ Light", color = textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(22.dp))

            // Search bar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(modifier = Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        placeholder = { Text("Search city...", color = subTextColor) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            cursorColor = textColor
                        ),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    loading = true
                                    error = ""
                                    val result = RetrofitInstance.api.getWeather(
                                        apiKey = "46243f96e78741efbe690228261205",
                                        city = city
                                    )
                                    weatherData = result
                                    AppState.incrementSearches()
                                    // Update cache if already a favourite
                                    if (AppState.favoriteCities.containsKey(result.location.name)) {
                                        AppState.favoriteCities[result.location.name] = result
                                    }
                                } catch (e: Exception) {
                                    error = "City not found. Try again!"
                                } finally {
                                    loading = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f))
                    ) { Text("🔍", fontSize = 18.sp) }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (loading) {
                CircularProgressIndicator(color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text("Fetching weather...", color = subTextColor)
            }

            if (error.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFF4444).copy(alpha = 0.25f))
                ) {
                    Text("⚠️ $error", color = textColor, modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center)
                }
            }

            // Weather data card
            weatherData?.let { data ->
                Spacer(Modifier.height(12.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // City name + favourite button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(data.location.name, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = textColor)
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (isFav) {
                                        AppState.favoriteCities.remove(data.location.name)
                                    } else {
                                        AppState.favoriteCities[data.location.name] = data
                                    }
                                }
                            ) {
                                Text(if (isFav) "❤️" else "🤍", fontSize = 22.sp)
                            }
                        }
                        Text(data.location.country, fontSize = 15.sp, color = subTextColor)

                        Spacer(Modifier.height(14.dp))

                        AsyncImage(
                            model = "https:${data.current.condition.icon}",
                            contentDescription = "Weather Icon",
                            modifier = Modifier.size(90.dp)
                        )

                        Text(
                            text = "${data.current.temp_c}°",
                            fontSize = 78.sp, fontWeight = FontWeight.Thin, color = textColor, lineHeight = 78.sp
                        )
                        Text(data.current.condition.text, fontSize = 18.sp, color = textColor.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)

                        Spacer(Modifier.height(6.dp))
                        Text("🕒 ${data.location.localtime}", fontSize = 12.sp, color = subTextColor)
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeatherStatCard("💧", "Humidity", "${data.current.humidity}%", Modifier.weight(1f), cardBg)
                    WeatherStatCard("💨", "Wind", "${data.current.wind_kph} km/h", Modifier.weight(1f), cardBg)
                    WeatherStatCard("🌡️", "Feels Like", "${data.current.feelslike_c}°C", Modifier.weight(1f), cardBg)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeatherStatCard("👁️", "Visibility", "${data.current.vis_km} km", Modifier.weight(1f), cardBg)
                    WeatherStatCard("🌬️", "UV Index", "${data.current.uv}", Modifier.weight(1f), cardBg)
                    WeatherStatCard("🔵", "Pressure", "${data.current.pressure_mb} mb", Modifier.weight(1f), cardBg)
                }
                Spacer(Modifier.height(24.dp))
            }

            // Empty state
            if (weatherData == null && !loading && error.isEmpty()) {
                Spacer(Modifier.height(40.dp))
                Text("🌍", fontSize = 72.sp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Search for any city\nto see the weather",
                    color = subTextColor,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Stat card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun WeatherStatCard(
    emoji: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    bg: Color = Color.White.copy(alpha = 0.15f)
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Favorites Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FavoritesScreen(onCityTapped: (String) -> Unit) {
    val darkMode by AppState.darkMode
    val favorites = AppState.favoriteCities  // live map

    val bgGradient = if (darkMode)
        listOf(Color(0xFF0B1120), Color(0xFF0F1F3D), Color(0xFF162032))
    else
        listOf(Color(0xFF1a1a2e), Color(0xFF16213e), Color(0xFF0f3460))

    val cardBg = Color.White.copy(alpha = if (darkMode) 0.07f else 0.12f)

    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(bgGradient))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(56.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("⭐ Favourites", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (favorites.isEmpty()) "No favourites yet" else "${favorites.size} saved cities",
                        fontSize = 13.sp, color = Color.White.copy(alpha = 0.45f)
                    )
                }
                // Dark mode toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .clickable { AppState.darkMode.value = !darkMode }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(if (darkMode) "🌙" else "☀️", fontSize = 18.sp)
                }
            }

            Spacer(Modifier.height(18.dp))

            if (favorites.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌐", fontSize = 60.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Search a city and tap ❤️\nto save it here",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites.entries.toList(), key = { it.key }) { (cityName, data) ->
                        FavoriteCityCard(
                            data = data,
                            cardBg = cardBg,
                            onTap = { onCityTapped(cityName) },
                            onRemove = { AppState.favoriteCities.remove(cityName) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun FavoriteCityCard(
    data: WeatherResponse,
    cardBg: Color,
    onTap: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = "https:${data.current.condition.icon}",
                    contentDescription = "Icon",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(data.location.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(data.current.condition.text, color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${data.current.temp_c}°C", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { onRemove() }, modifier = Modifier.size(32.dp)) {
                    Text("❌", fontSize = 14.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Profile Screen  (all stats from AppState)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ProfileScreen() {
    val darkMode by AppState.darkMode
    val totalSearches by AppState.totalSearches
    val favCount = AppState.favoriteCities.size
    val context = LocalContext.current
    val daysActive = remember { AppState.daysActive(context) }

    val bgGradient = if (darkMode)
        listOf(Color(0xFF0C0A15), Color(0xFF1A1030), Color(0xFF0F0C20))
    else
        listOf(Color(0xFF0f0c29), Color(0xFF302b63), Color(0xFF24243e))

    val cardBg = Color.White.copy(alpha = if (darkMode) 0.07f else 0.12f)

    val weatherStats = listOf(
        Triple("🌍", "Cities Searched", "$totalSearches"),
        Triple("⭐", "Favourites Saved", "$favCount"),
        Triple("📅", "Days Active", "$daysActive"),
        Triple("🔍", "Total Searches", "$totalSearches")
    )

    val preferences = listOf(
        Pair("🌡️", "Temperature Unit: Celsius"),
        Pair("💨", "Wind Speed: km/h"),
        Pair("🔔", "Weather Alerts: On"),
        Pair("🌙", "Dark Mode")   // handled separately with toggle
    )

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(bgGradient))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))

            // Avatar
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF4facfe), Color(0xFF0078ff)))),
                contentAlignment = Alignment.Center
            ) { Text("🌤️", fontSize = 40.sp) }

            Spacer(Modifier.height(12.dp))
            Text("Weather Explorer", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("SkySync Member", fontSize = 13.sp, color = Color.White.copy(alpha = 0.45f))

            Spacer(Modifier.height(24.dp))

            // Stats
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                weatherStats.forEach { (emoji, label, value) ->
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(emoji, fontSize = 18.sp)
                            Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(label, color = Color.White.copy(alpha = 0.45f), fontSize = 8.sp, textAlign = TextAlign.Center, lineHeight = 11.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Preferences card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Preferences", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))

                    preferences.forEachIndexed { index, (emoji, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(emoji, fontSize = 18.sp)
                                Spacer(Modifier.width(12.dp))
                                Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                            }
                            // Dark mode row gets an actual toggle
                            if (label == "🌙 Dark Mode" || index == preferences.lastIndex) {
                                Switch(
                                    checked = darkMode,
                                    onCheckedChange = { AppState.darkMode.value = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF4facfe)
                                    )
                                )
                            } else {
                                Text("›", color = Color.White.copy(alpha = 0.35f), fontSize = 18.sp)
                            }
                        }
                        if (index < preferences.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}