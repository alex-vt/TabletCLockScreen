package com.alexvt.tabletclockscreen

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.alexvt.tabletclockscreen.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class MainActivity : ComponentActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d("MainActivity", "onNewIntent")

        if (intent.getBooleanExtra("finish", false)) {
            Log.d("MainActivity", "onNewIntent finish true")
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate")

        if (intent.getBooleanExtra("finish", false)) {
            Log.d("MainActivity", "onCreate getBooleanExtra finish true")
            finish()
            return
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateTimeWhileResumed()
        updateWeatherWhileResumed()

        // Full-screen
        window.insetsController?.let { controller ->
            controller.hide(WindowInsets.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        startForegroundService(Intent(this, ClockVisibilityChangeEventMonitorService::class.java))
    }

    private fun updateTimeWhileResumed() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    val now = Date()
                    binding.textDate.text =
                        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now)
                    binding.textTime.text =
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                    delay(1.seconds)
                }
            }
        }
    }

    @SuppressLint("SetTextI18n") // no resource-based formatting needed
    private fun updateWeatherWhileResumed() {
        val apiKey = BuildConfig.OPEN_WEATHER_MAP_API_KEY
        val lat = BuildConfig.WEATHER_LATITUDE
        val lon = BuildConfig.WEATHER_LONGITUDE

        if (apiKey.isBlank() || lat.isBlank() || lon.isBlank()) {
            return
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    try {
                        val currentWeatherJson =
                            withContext(Dispatchers.IO) {
                                val url =
                                    URL("https://api.openweathermap.org/data/2.5/weather?lat=$lat&lon=$lon&appid=$apiKey&units=metric")
                                (url.openConnection() as HttpURLConnection)
                                    .apply {
                                        requestMethod = "GET"
                                        connectTimeout = 15000
                                        readTimeout = 15000
                                    }.inputStream
                                    .bufferedReader()
                                    .readText()
                            }

                        val forecastJson =
                            withContext(Dispatchers.IO) {
                                val url =
                                    URL("https://api.openweathermap.org/data/2.5/forecast?lat=$lat&lon=$lon&appid=$apiKey&units=metric")
                                (url.openConnection() as HttpURLConnection)
                                    .apply {
                                        requestMethod = "GET"
                                        connectTimeout = 15000
                                        readTimeout = 15000
                                    }.inputStream
                                    .bufferedReader()
                                    .readText()
                            }

                        val currentJson = JSONObject(currentWeatherJson)
                        val currentTemperature =
                            currentJson.getJSONObject("main").getDouble("temp").roundToInt()
                        val weatherArray = currentJson.getJSONArray("weather")
                        val currentCondition =
                            if (weatherArray.length() > 0) {
                                weatherArray.getJSONObject(0).getString("main").lowercase()
                            } else {
                                ""
                            }

                        val precipitationConditionList =
                            listOf("rain", "drizzle", "thunderstorm", "snow", "sleet")
                        val precipitationEmojiMap =
                            mapOf(
                                "rain" to "💧",
                                "drizzle" to "🌧",
                                "thunderstorm" to "⛈️",
                                "snow" to "❄️",
                                "sleet" to "🌨️",
                            )

                        binding.textWeatherTemperatureNow.text =
                            "$currentTemperature° ${precipitationEmojiMap.getOrDefault(currentCondition, defaultValue = "")}"

                        val forecastData = JSONObject(forecastJson)
                        val hourlyArray = forecastData.getJSONArray("list")

                        val (minutesUntilPrecipitation, upcomingConditionEmoji) =
                            (0 until hourlyArray.length())
                                .asSequence()
                                .map { hourlyArray.getJSONObject(it) }
                                .filter { hourly ->
                                    val probabilityOfPrecipitation = hourly.getDouble("pop")
                                    probabilityOfPrecipitation > 0.3
                                }.mapNotNull { hourly ->
                                    val forecastTimestampSeconds = hourly.getLong("dt")
                                    val minutesFromNow =
                                        (forecastTimestampSeconds - System.currentTimeMillis() / 1000) / 60
                                    val condition =
                                        hourly
                                            .getJSONArray("weather")
                                            .takeIf { it.length() > 0 }
                                            ?.getJSONObject(0)
                                            ?.getString("main")
                                            ?.lowercase()
                                    if (condition in precipitationConditionList) {
                                        Pair(minutesFromNow, precipitationEmojiMap[condition])
                                    } else {
                                        null
                                    }
                                }.firstOrNull()
                                ?: Pair(null, "")

                        binding.textWeatherRainWarningSoon.text =
                            when {
                                currentCondition in precipitationConditionList -> "" // already raining or snowing, no need to warn
                                minutesUntilPrecipitation == null -> ""
                                minutesUntilPrecipitation in 1..20 -> "$upcomingConditionEmoji in 15 min"
                                minutesUntilPrecipitation in 21..35 -> "$upcomingConditionEmoji in 30 min"
                                minutesUntilPrecipitation in 36..50 -> "$upcomingConditionEmoji in 45 min"
                                minutesUntilPrecipitation in 51..90 -> "$upcomingConditionEmoji in 1 hr"
                                minutesUntilPrecipitation in 91..150 -> "$upcomingConditionEmoji in 2 hrs"
                                minutesUntilPrecipitation in 151..210 -> "$upcomingConditionEmoji in 3 hrs"
                                else -> ""
                            }

                        Log.d("MainActivity", "Weather updated")
                    } catch (_: CancellationException) {
                        // no-op
                    } catch (throwable: Throwable) {
                        Log.e("MainActivity", "Weather update failed", throwable)
                        binding.textWeatherTemperatureNow.text = ""
                        binding.textWeatherRainWarningSoon.text = ""
                    }

                    delay(15.minutes)
                }
            }
        }
    }
}
