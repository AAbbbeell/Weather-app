package com.example.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WeatherDashboardScreen(
    viewModel: WeatherViewModel,
    modifier: Modifier = Modifier,
    onPermissionRequestNeeded: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val currentCode = uiState.forecast?.current?.weatherCode ?: 0
    val gradients = getThemeGradients(uiState.themePackIndex, currentCode)
    val isDark = isThemeDark(uiState.themePackIndex, currentCode)

    val textColor = if (isDark) Color.White else Color(0xFF1E1E2C)
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.7f) else Color(0xFF1E1E2C).copy(alpha = 0.7f)

    // Trigger permission checks or fetch weather on first launch
    LaunchedEffect(Unit) {
        viewModel.requestLocationGpsUpdate(context, onPermissionRequestNeeded)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(gradients)
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App branding & Theme pickers
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Weather Tracker",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Location-aware & intelligent forecasts",
                            fontSize = 12.sp,
                            color = subtitleColor
                        )
                    }

                    // Theme selector button
                    var showThemeMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showThemeMenu = true },
                            modifier = Modifier.testTag("theme_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Switch Theme System",
                                tint = textColor
                            )
                        }

                        DropdownMenu(
                            expanded = showThemeMenu,
                            onDismissRequest = { showThemeMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Auto Weather-Reactive 🌌") },
                                onClick = { viewModel.setThemePack(0); showThemeMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Sunny Gold ☀️") },
                                onClick = { viewModel.setThemePack(1); showThemeMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Midnight Indigo 🌌") },
                                onClick = { viewModel.setThemePack(2); showThemeMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Misty Sage Teal 🍃") },
                                onClick = { viewModel.setThemePack(3); showThemeMenu = false }
                            )
                        }
                    }
                }
            }

            // Search engine block
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search icon",
                                tint = textColor.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            TextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.updateSearchQuery(it) },
                                placeholder = { Text("Find city forecasts...", color = textColor.copy(alpha = 0.5f)) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("city_search_input")
                            )

                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.clearSearch() }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search query",
                                        tint = textColor
                                    )
                                }
                            }

                            // Trigger GPS updater button
                            IconButton(
                                onClick = { viewModel.requestLocationGpsUpdate(context, onPermissionRequestNeeded) },
                                modifier = Modifier.testTag("gps_locate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "locate using device GPS",
                                    tint = if (isDark) Color(0xFFFFD54F) else Color(0xFF1976D2)
                                )
                            }
                        }

                        // Display Geocoding Search Recommendations dropdown inline
                        if (uiState.searchResults.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = textColor.copy(alpha = 0.1f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "RECOMMENDED AREAS:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = textColor.copy(alpha = 0.5f),
                                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                uiState.searchResults.forEach { result ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { viewModel.addFavorite(result.name, result.latitude, result.longitude) }
                                            .padding(vertical = 10.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = result.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = textColor
                                            )
                                            Text(
                                                text = "${result.admin1 ?: ""}, ${result.country ?: ""}",
                                                fontSize = 12.sp,
                                                color = subtitleColor
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "add to favorites list",
                                            tint = if (isDark) Color(0xFFFFD54F) else Color(0xFF1976D2)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned favorite locations quick list
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SAVED PLACES",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor.copy(alpha = 0.6f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    if (uiState.favoritesList.isEmpty()) {
                        Text(
                            text = "No favorited places yet. Try search above or click GPS to cache your area!",
                            fontSize = 13.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(uiState.favoritesList) { fav ->
                                val isSelected = uiState.currentFavorite?.id == fav.id
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.15f)
                                        } else {
                                            if (isDark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.65f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .width(150.dp)
                                        .clickable { viewModel.selectLocation(fav) }
                                        .testTag("fav_city_${fav.name}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (fav.isGpsLocation) "📍 ${fav.name}" else fav.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = textColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!fav.isGpsLocation) {
                                                IconButton(
                                                    onClick = { viewModel.removeFavorite(fav) },
                                                    modifier = Modifier.size(20.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "delete favorite",
                                                        tint = textColor.copy(alpha = 0.5f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "lat: ${"%.2f".format(fav.latitude)}, lon: ${"%.2f".format(fav.longitude)}",
                                            fontSize = 9.sp,
                                            color = subtitleColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // In-app Severe Alert notifications banner
            if (uiState.activeWarningsInForecast.isNotEmpty()) {
                item {
                    val pulseTransition = rememberInfiniteTransition(label = "pulse")
                    val alphaPulse by pulseTransition.animateFloat(
                        initialValue = 0.5f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "alpha"
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFD32F2F).copy(alpha = alphaPulse)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(6.dp, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Pulsing alert warning icon",
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SEVERE WEATHER ALERTS",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            uiState.activeWarningsInForecast.forEach { msg ->
                                Text(
                                    text = "• $msg",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.fireSystemAlertNotifications(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(text = "Trigger System Notification 🔔", color = Color(0xFFD32F2F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Significant movement detect banner
            if (uiState.movementPrompt) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0288D1)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = "Movement coordinates changed alert icon",
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Significant Movement Detected!",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "You have traveled over 10km. Refresh weather for your new area?",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.requestLocationGpsUpdate(context, onPermissionRequestNeeded) }) {
                                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Accept movement update", tint = Color.White)
                                }
                                IconButton(onClick = { viewModel.dismissMovementPrompt() }) {
                                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Dismiss movement update", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Main central Active Forecast Hero template
            item {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = textColor)
                    }
                } else if (uiState.forecast == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Awaiting Location forecast selection...",
                            fontSize = 16.sp,
                            color = textColor
                        )
                    }
                } else {
                    val forecast = uiState.forecast!!
                    val current = forecast.current!!
                    val weatherConditionText = getWeatherCodeLabel(current.weatherCode)

                    Card(
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color.Black.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(12.dp, RoundedCornerShape(32.dp))
                            .testTag("active_forecast_hero")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Location geocoded city name & coordinates
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "location icon pin",
                                    tint = if (isDark) Color(0xFFFFD54F) else Color(0xFF1565C0),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = uiState.currentFavorite?.name ?: "Current Focus Area",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = textColor
                                )
                            }
                            Text(
                                text = "lat: ${"%.4f".format(forecast.latitude)} • lon: ${"%.4f".format(forecast.longitude)}",
                                fontSize = 11.sp,
                                color = subtitleColor
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Animated weather status drawing canvas representation
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .shadow(4.dp, CircleShape, clip = false),
                                contentAlignment = Alignment.Center
                            ) {
                                WeatherIconRouter(current.weatherCode)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Weather label
                            Text(
                                text = weatherConditionText.uppercase(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = textColor,
                                letterSpacing = 2.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Big physical Celsius temperature label
                            Text(
                                text = "${current.temperature.toInt()}°C",
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.testTag("hero_temperature_label")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Max: ${forecast.daily?.tempMax?.firstOrNull()?.toInt() ?: 0}°C",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "•",
                                    color = textColor.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "Min: ${forecast.daily?.tempMin?.firstOrNull()?.toInt() ?: 0}°C",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor.copy(alpha = 0.8f)
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider(color = textColor.copy(alpha = 0.12f))
                            Spacer(modifier = Modifier.height(16.dp))

                            // Weather Metrics Grid (humidity, apparent feels-like temperature, wind, and UV)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricItem(
                                    icon = Icons.Filled.WaterDrop,
                                    title = "HUMIDITY",
                                    value = "${current.humidity.toInt()}%",
                                    color = textColor
                                )
                                MetricItem(
                                    icon = Icons.Filled.Face,
                                    title = "FEELS LIKE",
                                    value = "${current.apparentTemperature.toInt()}°C",
                                    color = textColor
                                )
                                MetricItem(
                                    icon = Icons.Filled.Air,
                                    title = "WIND",
                                    value = "${current.windSpeed.toInt()} km/h",
                                    color = textColor
                                )
                                MetricItem(
                                    icon = Icons.Filled.WbSunny,
                                    title = "UV INDEX",
                                    value = "${current.uvIndex.toInt()}",
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }

            // Gemini Intelligent Daily Briefing panel
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "AI intelligence icon",
                                    tint = if (isDark) Color(0xFF81D4FA) else Color(0xFF0288D1)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Intelligent AI Companion",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = textColor
                                )
                            }

                            IconButton(
                                onClick = { viewModel.triggerAutoAIBriefing() },
                                modifier = Modifier.testTag("ai_reanalyze_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reanalyze AI forecasts",
                                    tint = textColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.aiBriefingLoading) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = textColor, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Calculating suitability score & outfits...",
                                    fontSize = 11.sp,
                                    color = subtitleColor
                                )
                            }
                        } else if (uiState.aiBriefingText.isEmpty()) {
                            Text(
                                text = "Briefing not loaded. Select or refresh weather coordinates, then tap the analyze button above!",
                                fontSize = 13.sp,
                                color = subtitleColor
                            )
                        } else {
                            val rawText = uiState.aiBriefingText
                            val scoreMatch = Regex("DAY\\s+SCORE:\\s*(\\d+)/100", RegexOption.IGNORE_CASE).find(rawText)
                            val score = scoreMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 75
                            val cleanedBriefing = rawText.replace(Regex("DAY\\s+SCORE:\\s*\\d+/100", RegexOption.IGNORE_CASE), "").trim()

                            Column {
                                // Simple Day score circular meter row
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .background(
                                                color = getScoreBgColor(score),
                                                shape = CircleShape
                                            )
                                    ) {
                                        Text(
                                            text = "$score",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "DYNAMIC OUTDOOR RATING",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = textColor.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = getScorePhrase(score),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    }
                                }

                                Text(
                                    text = cleanedBriefing,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = textColor.copy(alpha = 0.95f),
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            }

            // User target activities selection cards
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsRun,
                                contentDescription = "running settings",
                                tint = textColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Your Activities",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = textColor
                            )
                        }
                        Text(
                            text = "AI analyzes these activities to generate custom guidelines.",
                            fontSize = 11.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.activitiesConfig.forEach { config ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.toggleActivity(config.activityKey, !config.isEnabled) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = config.label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = textColor
                                    )
                                    Switch(
                                        checked = config.isEnabled,
                                        onCheckedChange = { viewModel.toggleActivity(config.activityKey, it) },
                                        modifier = Modifier.scale(0.85f).testTag("switch_activity_${config.activityKey}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Threshold Custom Alerts Panel
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Notification thresholds panel icon",
                                tint = textColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Define Alert Limits",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = textColor
                            )
                        }
                        Text(
                            text = "Get in-app banners and notifications if limits are crossed.",
                            fontSize = 11.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.alertsConfig.forEach { alert ->
                                val labelText = when (alert.alertType) {
                                    "rain" -> "Rain Probability > ${alert.targetValue.toInt()}%"
                                    "uv" -> "Danger UV Index > ${alert.targetValue.toInt()}"
                                    "temp_cold" -> "Temperature Cold Threshold < ${alert.targetValue.toInt()}°C"
                                    else -> "Daily Forecast Greeting"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = labelText,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = textColor
                                        )
                                        // Slider or subtle manual toggle incrementers
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Text(text = "Limit: ${alert.targetValue.toInt()}", fontSize = 11.sp, color = subtitleColor)
                                            Row {
                                                Text(
                                                    text = "[-]",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = textColor,
                                                    modifier = Modifier
                                                        .clickable {
                                                            val newValue = (alert.targetValue - 1).coerceAtLeast(1.0)
                                                            viewModel.toggleAlert(alert.alertType, alert.isEnabled, newValue)
                                                        }
                                                        .padding(horizontal = 6.dp)
                                                )
                                                Text(
                                                    text = "[+]",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = textColor,
                                                    modifier = Modifier
                                                        .clickable {
                                                            val newValue = (alert.targetValue + 1).coerceAtMost(100.0)
                                                            viewModel.toggleAlert(alert.alertType, alert.isEnabled, newValue)
                                                        }
                                                        .padding(horizontal = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    Switch(
                                        checked = alert.isEnabled,
                                        onCheckedChange = { viewModel.toggleAlert(alert.alertType, it, alert.targetValue) },
                                        modifier = Modifier.scale(0.85f).testTag("switch_alert_${alert.alertType}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun MetricItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = color.copy(alpha = 0.8f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = color
        )
    }
}

@Composable
fun WeatherIconRouter(code: Int) {
    when (code) {
        0 -> AnimatedSunIcon()
        1, 2, 3 -> AnimatedCloudyIcon()
        45, 48 -> AnimatedCloudyIcon()
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99 -> AnimatedRainyIcon()
        71, 73, 75, 77, 85, 86 -> AnimatedSnowyIcon()
        else -> AnimatedSunIcon()
    }
}

fun getThemeGradients(themeIndex: Int, weatherCode: Int): List<Color> {
    if (themeIndex == 0) {
        return when (weatherCode) {
            0, 1 -> listOf(Color(0xFFFFF176), Color(0xFFF57C00)) // Sunshine Golden
            2, 3, 45, 48 -> listOf(Color(0xFFCFD8DC), Color(0xFF607D8B)) // Mist Slate grey
            71, 73, 75, 77, 85, 86 -> listOf(Color(0xFFE0F7FA), Color(0xFF00ACC1)) // Snowy Powder blue
            else -> listOf(Color(0xFF0D47A1), Color(0xFF1A237E)) // Rainy navy dark blue
        }
    }
    return when (themeIndex) {
        1 -> listOf(Color(0xFFFFF9C4), Color(0xFFFBC02D)) // Sunny Gold
        2 -> listOf(Color(0xFF1E1B4B), Color(0xFF090514)) // Cosmic Deep Indigo
        3 -> listOf(Color(0xFFE0F2F1), Color(0xFF00695C)) // Fog Sage Teal
        else -> listOf(Color(0xFF1A1A1A), Color(0xFF000000)) // Ash Black
    }
}

fun isThemeDark(themeIndex: Int, weatherCode: Int): Boolean {
    if (themeIndex == 0) {
        // Light color scheme for Sunny, dark/deep gradient schemes for Foggy or Rainy storms
        return weatherCode !in listOf(0, 1)
    }
    return themeIndex == 2 || themeIndex == 4
}

fun getScoreBgColor(score: Int): Color {
    return when {
        score >= 80 -> Color(0xFF4CAF50) // Green
        score >= 50 -> Color(0xFFFF9800) // Orange Warning
        else -> Color(0xFFF44336) // Red bad
    }
}

fun getScorePhrase(score: Int): String {
    return when {
        score >= 80 -> "Excellent weather for active outdoor tasks! 🟢"
        score >= 50 -> "Watch conditions closely. Stay prepared! 🟡"
        else -> "Skip outer events. Prefer indoor shelter! 🔴"
    }
}

private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.size((48 * scale).dp)
)

fun getWeatherCodeLabel(code: Int): String {
    return when (code) {
        0 -> "Clear Sky"
        1, 2, 3 -> "Partly Cloudy"
        45, 48 -> "Foggy & Misty"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61, 63, 65 -> "Continuous Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75 -> "Snowy Weather"
        77 -> "Snow Grains"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Heavy Thunderstorms"
        else -> "Moderate Weather"
    }
}
