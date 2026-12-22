package com.attan.forge.core.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class WorldRadioRating(
    val cc: String,
    val country: String,
    val stationName: String,
    val date: String,
    val rating: Int, // 1..5 stars
    val note: String = "",
)

data class WorldRadioUiState(
    val todayStation: WorldStation,
    val isFromMissedQueue: Boolean = false,
    val missedQueueCount: Int = 0,
    val playedToday: Boolean = false,
    val todayRating: Int? = null,
    val failedNotice: String? = null,
    val countriesExploredCount: Int = 0,
    val totalCountries: Int = WorldRadioCatalog.STATIONS.size,
)

/**
 * Daily World Radio Roulette scheduler:
 * - 1 shuffled station per country per day across 84 live-verified countries.
 * - Strictly NO skipping mid-session — only Play / Stop (or switch to one of the 8 regular gym radios).
 * - If today's station is unavailable on Play, pushes it onto a persistent FIFO [missedQueue]
 *   and immediately advances to the next country; on the next day/session, retries the head of [missedQueue] first.
 * - Persists 1..5 star ratings so AI agents know Attan's country/music preferences.
 */
object WorldRadioManager {
    private const val PREFS_NAME = "forge_world_radio_prefs"
    private const val KEY_DECK = "deck_csv"
    private const val KEY_DECK_POS = "deck_pos"
    private const val KEY_ASSIGNED_DATE = "assigned_date"
    private const val KEY_ASSIGNED_CC = "assigned_cc"
    private const val KEY_ASSIGNED_FROM_QUEUE = "assigned_from_queue"
    private const val KEY_PLAYED_DATE = "played_date"
    private const val KEY_MISSED_QUEUE = "missed_queue_csv"
    private const val KEY_EXPLORED = "explored_csv"
    private const val KEY_RATINGS = "ratings_json"

    private const val MAX_FAILOVERS_PER_SESSION = 5

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private var failoversThisAttempt = 0
    private val triedTodayInSession = mutableSetOf<String>()

    private val _uiState = MutableStateFlow(WorldRadioUiState(todayStation = WorldRadioCatalog.STATIONS.first()))
    val uiState: StateFlow<WorldRadioUiState> = _uiState.asStateFlow()

    private val _ratings = MutableStateFlow<List<WorldRadioRating>>(emptyList())
    val ratings: StateFlow<List<WorldRadioRating>> = _ratings.asStateFlow()

    fun ensureInitialized(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()

        // 1. Load or create shuffled 84-country deck
        var deck = prefs.getString(KEY_DECK, "")
            .orEmpty().split(",").filter { WorldRadioCatalog.byCountryCode(it) != null }
        if (deck.size < WorldRadioCatalog.STATIONS.size) {
            val existingSet = deck.toSet()
            val remaining = WorldRadioCatalog.STATIONS.map { it.cc }.filter { it !in existingSet }.shuffled()
            deck = deck + remaining
            prefs.edit().putString(KEY_DECK, deck.joinToString(",")).apply()
        }

        // 2. Load missed queue & ratings
        val missed = prefs.getString(KEY_MISSED_QUEUE, "")
            .orEmpty().split(",").filter { WorldRadioCatalog.byCountryCode(it) != null }.toMutableList()
        val loadedRatings = runCatching {
            val raw = prefs.getString(KEY_RATINGS, "[]") ?: "[]"
            json.decodeFromString<List<WorldRadioRating>>(raw)
        }.getOrDefault(emptyList())
        _ratings.value = loadedRatings

        // 3. Assign today's station if new day (checking missedQueue FIRST!)
        val prevDate = prefs.getString(KEY_ASSIGNED_DATE, "") ?: ""
        var assignedCc = prefs.getString(KEY_ASSIGNED_CC, "") ?: ""
        var fromQueue = prefs.getBoolean(KEY_ASSIGNED_FROM_QUEUE, false)
        var deckPos = prefs.getInt(KEY_DECK_POS, 0)

        if (prevDate != today || WorldRadioCatalog.byCountryCode(assignedCc) == null) {
            triedTodayInSession.clear()
            failoversThisAttempt = 0
            if (missed.isNotEmpty()) {
                assignedCc = missed.first()
                fromQueue = true
            } else {
                if (deckPos >= deck.size) {
                    deck = WorldRadioCatalog.STATIONS.map { it.cc }.shuffled()
                    deckPos = 0
                    prefs.edit().putString(KEY_DECK, deck.joinToString(",")).apply()
                }
                assignedCc = deck[deckPos]
                deckPos += 1
                fromQueue = false
            }
            prefs.edit()
                .putString(KEY_ASSIGNED_DATE, today)
                .putString(KEY_ASSIGNED_CC, assignedCc)
                .putBoolean(KEY_ASSIGNED_FROM_QUEUE, fromQueue)
                .putInt(KEY_DECK_POS, deckPos)
                .apply()
        }

        val station = WorldRadioCatalog.byCountryCode(assignedCc) ?: WorldRadioCatalog.STATIONS.first()
        val explored = prefs.getString(KEY_EXPLORED, "").orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        val playedToday = prefs.getString(KEY_PLAYED_DATE, "") == today
        val todayRating = loadedRatings.firstOrNull { it.cc == station.cc && it.date == today }?.rating

        _uiState.value = WorldRadioUiState(
            todayStation = station,
            isFromMissedQueue = fromQueue,
            missedQueueCount = missed.size,
            playedToday = playedToday,
            todayRating = todayRating,
            countriesExploredCount = explored.size,
            totalCountries = WorldRadioCatalog.STATIONS.size,
        )
    }

    fun resetAttemptBudget() {
        failoversThisAttempt = 0
    }

    /** Called by MusicStreamService once today's World Radio station actually enters STATE_READY. */
    fun onStationSucceeded(context: Context, cc: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        failoversThisAttempt = 0

        val missed = prefs.getString(KEY_MISSED_QUEUE, "")
            .orEmpty().split(",").filter { WorldRadioCatalog.byCountryCode(it) != null }.toMutableList()
        missed.remove(cc)

        val explored = prefs.getString(KEY_EXPLORED, "").orEmpty().split(",").filter { it.isNotBlank() }.toMutableSet()
        explored.add(cc)

        prefs.edit()
            .putString(KEY_MISSED_QUEUE, missed.joinToString(","))
            .putString(KEY_PLAYED_DATE, today)
            .putString(KEY_ASSIGNED_CC, cc)
            .putString(KEY_ASSIGNED_DATE, today)
            .putString(KEY_EXPLORED, explored.joinToString(","))
            .apply()

        val station = WorldRadioCatalog.byCountryCode(cc) ?: _uiState.value.todayStation
        val todayRating = _ratings.value.firstOrNull { it.cc == cc && it.date == today }?.rating
        _uiState.update {
            it.copy(
                todayStation = station,
                isFromMissedQueue = false,
                missedQueueCount = missed.size,
                playedToday = true,
                todayRating = todayRating,
                failedNotice = null,
                countriesExploredCount = explored.size,
            )
        }
    }

    /**
     * Called when a World Radio station fails to stream.
     * Pushes the failed station into the persistent FIFO missedQueue and returns the next fallback station
     * (or null if we hit the per-tap failover cap so offline mode doesn't loop forever).
     */
    fun onStationFailed(context: Context, failedCc: String): WorldStation? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        triedTodayInSession.add(failedCc)

        val missed = prefs.getString(KEY_MISSED_QUEUE, "")
            .orEmpty().split(",").filter { WorldRadioCatalog.byCountryCode(it) != null }.toMutableList()
        if (failedCc !in missed && WorldRadioCatalog.byCountryCode(failedCc) != null) {
            missed.add(failedCc)
        }
        prefs.edit().putString(KEY_MISSED_QUEUE, missed.joinToString(",")).apply()

        failoversThisAttempt += 1
        val failedCountry = WorldRadioCatalog.byCountryCode(failedCc)?.country ?: failedCc
        if (failoversThisAttempt >= MAX_FAILOVERS_PER_SESSION) {
            _uiState.update {
                it.copy(
                    missedQueueCount = missed.size,
                    failedNotice = "No connection or stations offline — $failedCountry queued for next session.",
                )
            }
            return null
        }

        // Choose next untried country: remaining missedQueue first, else next in deck
        val deck = prefs.getString(KEY_DECK, "")
            .orEmpty().split(",").filter { WorldRadioCatalog.byCountryCode(it) != null }
            .ifEmpty { WorldRadioCatalog.STATIONS.map { it.cc } }
        var deckPos = prefs.getInt(KEY_DECK_POS, 0)

        var nextCc: String? = missed.firstOrNull { it !in triedTodayInSession }
        var fromQueue = nextCc != null
        if (nextCc == null) {
            var guard = 0
            while (guard < deck.size) {
                if (deckPos >= deck.size) deckPos = 0
                val cand = deck[deckPos]
                deckPos += 1
                guard += 1
                if (cand !in triedTodayInSession) {
                    nextCc = cand
                    break
                }
            }
        }
        val nextStation = WorldRadioCatalog.byCountryCode(nextCc) ?: return null

        prefs.edit()
            .putString(KEY_ASSIGNED_DATE, today)
            .putString(KEY_ASSIGNED_CC, nextStation.cc)
            .putBoolean(KEY_ASSIGNED_FROM_QUEUE, fromQueue)
            .putInt(KEY_DECK_POS, deckPos)
            .apply()

        _uiState.update {
            it.copy(
                todayStation = nextStation,
                isFromMissedQueue = fromQueue,
                missedQueueCount = missed.size,
                failedNotice = "$failedCountry offline → queued! Switched to ${nextStation.country}.",
            )
        }
        return nextStation
    }

    fun rateToday(context: Context, rating: Int, note: String = "") {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val st = _uiState.value.todayStation
        val clamped = rating.coerceIn(1, 5)
        val updated = _ratings.value
            .filterNot { it.cc == st.cc && it.date == today } +
            WorldRadioRating(
                cc = st.cc,
                country = st.country,
                stationName = st.stationName,
                date = today,
                rating = clamped,
                note = note.trim(),
            )
        _ratings.value = updated.sortedByDescending { it.date }
        prefs.edit().putString(KEY_RATINGS, json.encodeToString(_ratings.value)).apply()
        _uiState.update { it.copy(todayRating = clamped) }
    }

    fun readRatingsSnapshot(context: Context): List<WorldRadioRating> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return runCatching {
            val raw = prefs.getString(KEY_RATINGS, "[]") ?: "[]"
            json.decodeFromString<List<WorldRadioRating>>(raw)
        }.getOrDefault(emptyList())
    }
}
