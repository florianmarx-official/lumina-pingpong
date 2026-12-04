package com.example.pingpong

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class LeaderboardEntry(
    val uid: String,
    val displayName: String,
    val score: Long,
    val wins: Long,
    val rank: Int = 0
)

/**
 * Online highscores via Firestore.
 * Collection: pingpong_leaderboard/{difficulty}/scores/{playerId}
 * Score = cumulative points (higher is better).
 *
 * Also keeps a small local mirror so the UI is never empty after a win
 * when the network is flaky.
 */
class LeaderboardRepository private constructor(
    private val context: Context
) {
    private val prefs = context.getSharedPreferences("pingpong_online", Context.MODE_PRIVATE)

    private val firebaseReady: Boolean by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Firebase init failed", e)
            false
        }
    }

    val isAvailable: Boolean get() = firebaseReady

    private fun auth(): FirebaseAuth? =
        if (firebaseReady) FirebaseAuth.getInstance() else null

    private fun db(): FirebaseFirestore? =
        if (firebaseReady) FirebaseFirestore.getInstance() else null

    private fun devicePlayerId(): String {
        prefs.getString(KEY_PLAYER_ID, null)?.let { return it }
        val id = "dev_" + UUID.randomUUID().toString().replace("-", "").take(20)
        prefs.edit().putString(KEY_PLAYER_ID, id).apply()
        return id
    }

    fun getDisplayName(): String {
        val name = prefs.getString(KEY_DISPLAY_NAME, null)?.trim().orEmpty()
        return name.ifBlank { "Spieler" }
    }

    fun setDisplayName(name: String) {
        val trimmed = name.trim().take(24).ifBlank { "Spieler" }
        // commit: sofort lesbar (apply() ist asynchron)
        prefs.edit().putString(KEY_DISPLAY_NAME, trimmed).commit()
        // Auch alle lokalen Highscore-Spiegel umbenennen
        val editor = prefs.edit()
        for (diff in Difficulty.entries) {
            val score = prefs.getLong(localKey(diff, "score"), -1L)
            if (score >= 0) {
                editor.putString(localKey(diff, "name"), trimmed)
            }
        }
        editor.commit()
    }

    /**
     * Anzeigename lokal + in allen Online-Highscore-Docs dieses Spielers setzen.
     * @return Fehlertext oder null bei Erfolg
     */
    suspend fun updateDisplayNameEverywhere(name: String): String? {
        val trimmed = name.trim().take(24).ifBlank { "Spieler" }
        setDisplayName(trimmed)

        if (!firebaseReady) return null // lokal ok

        val playerId = ensurePlayerId()
        val firestore = db() ?: return null

        var lastError: String? = null
        for (diff in Difficulty.entries) {
            try {
                val doc = firestore
                    .collection(COLLECTION)
                    .document(diff.name)
                    .collection("scores")
                    .document(playerId)
                val snap = doc.get().await()
                if (!snap.exists()) continue
                val score = snap.getLong("score") ?: 0L
                val wins = snap.getLong("wins") ?: 0L
                // Full set so rules hasAll() passes
                doc.set(
                    mapOf(
                        "displayName" to trimmed,
                        "score" to score,
                        "wins" to wins,
                        "updatedAt" to System.currentTimeMillis(),
                        "difficulty" to diff.name
                    )
                ).await()
                saveLocal(diff, score, wins, trimmed)
                Log.i(TAG, "rename OK ${diff.name} -> $trimmed")
            } catch (e: Exception) {
                Log.e(TAG, "rename FAILED ${diff.name}", e)
                lastError = e.message ?: "Online-Name nicht aktualisiert"
            }
        }
        return lastError
    }

    /**
     * Always returns a stable player id when possible.
     * Prefer Firebase Auth uid (Google or anonymous), else device id.
     */
    suspend fun ensurePlayerId(): String {
        if (!firebaseReady) return devicePlayerId()

        try {
            AuthRepository.getInstance(context).ensureSignedIn()?.let { return it }
        } catch (e: Exception) {
            Log.w(TAG, "AuthRepository.ensureSignedIn failed", e)
        }

        val auth = auth()
        auth?.currentUser?.uid?.let { return it }

        if (auth != null) {
            try {
                val uid = auth.signInAnonymously().await().user?.uid
                if (!uid.isNullOrBlank()) return uid
            } catch (e: Exception) {
                Log.w(TAG, "Anonymous sign-in failed (enable Anonymous Auth in Firebase Console)", e)
            }
        }
        return devicePlayerId()
    }

    private fun localKey(difficulty: Difficulty, field: String) =
        "local_${difficulty.name}_$field"

    private fun saveLocal(difficulty: Difficulty, score: Long, wins: Long, name: String) {
        prefs.edit()
            .putLong(localKey(difficulty, "score"), score)
            .putLong(localKey(difficulty, "wins"), wins)
            .putString(localKey(difficulty, "name"), name)
            .apply()
    }

    private fun loadLocal(difficulty: Difficulty): LeaderboardEntry? {
        val score = prefs.getLong(localKey(difficulty, "score"), -1L)
        if (score < 0) return null
        val wins = prefs.getLong(localKey(difficulty, "wins"), 0L)
        val name = prefs.getString(localKey(difficulty, "name"), null) ?: getDisplayName()
        return LeaderboardEntry(
            uid = "local",
            displayName = name,
            score = score,
            wins = wins,
            rank = 1
        )
    }

    /**
     * Call this as soon as the human wins a 1P match (not only when leaving the screen).
     * @return Pair(newScore, errorMessage?) — errorMessage null on success
     */
    suspend fun submitWin(
        difficulty: Difficulty,
        pointsGained: Int,
        displayName: String
    ): Pair<Long?, String?> {
        if (pointsGained <= 0) return null to "Keine Punkte"

        val name = displayName.trim().take(24).ifBlank { getDisplayName() }
        setDisplayName(name)

        // Always update local mirror first
        val localPrev = loadLocal(difficulty)
        val localScore = (localPrev?.score ?: 0L) + pointsGained
        val localWins = (localPrev?.wins ?: 0L) + 1L
        saveLocal(difficulty, localScore, localWins, name)

        if (!firebaseReady) {
            Log.w(TAG, "submitWin: Firebase not ready — local only")
            return localScore to "Nur lokal gespeichert (Firebase offline)"
        }

        val playerId = ensurePlayerId()
        val firestore = db()
        if (firestore == null) {
            return localScore to "Firestore nicht verfügbar"
        }

        return try {
            val doc = firestore
                .collection(COLLECTION)
                .document(difficulty.name)
                .collection("scores")
                .document(playerId)

            val existing = doc.get().await()
            val prevScore = existing.getLong("score") ?: 0L
            val prevWins = existing.getLong("wins") ?: 0L
            // Prefer higher of local vs cloud in case of partial sync
            val newScore = maxOf(prevScore + pointsGained, localScore)
            val newWins = maxOf(prevWins + 1, localWins)

            // Use plain set (not merge) with full document so rules hasAll() always passes
            doc.set(
                mapOf(
                    "displayName" to name,
                    "score" to newScore,
                    "wins" to newWins,
                    "updatedAt" to System.currentTimeMillis(),
                    "difficulty" to difficulty.name
                )
            ).await()

            saveLocal(difficulty, newScore, newWins, name)
            Log.i(TAG, "submitWin OK ${difficulty.name} score=$newScore player=$playerId")
            newScore to null
        } catch (e: Exception) {
            Log.e(TAG, "submitWin FAILED ${difficulty.name}", e)
            localScore to (e.message ?: "Upload fehlgeschlagen")
        }
    }

    suspend fun fetchTop(difficulty: Difficulty, limit: Int = 25): Pair<List<LeaderboardEntry>, String?> {
        val firestore = db()
        if (firestore == null) {
            val local = loadLocal(difficulty)?.let { listOf(it) } ?: emptyList()
            return local to if (local.isEmpty()) "Offline" else "Nur lokale Daten"
        }

        // 1) Preferred: server orderBy
        try {
            val snap = firestore
                .collection(COLLECTION)
                .document(difficulty.name)
                .collection("scores")
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            val list = snap.documents.mapIndexed { index, d ->
                LeaderboardEntry(
                    uid = d.id,
                    displayName = d.getString("displayName") ?: "Spieler",
                    score = d.getLong("score") ?: 0L,
                    wins = d.getLong("wins") ?: 0L,
                    rank = index + 1
                )
            }
            if (list.isNotEmpty()) {
                Log.i(TAG, "fetchTop orderBy OK ${difficulty.name} n=${list.size}")
                return list to null
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchTop orderBy failed, fallback get-all: ${e.message}")
        }

        // 2) Fallback: load all docs and sort client-side (no composite index needed)
        return try {
            val snap = firestore
                .collection(COLLECTION)
                .document(difficulty.name)
                .collection("scores")
                .get()
                .await()

            val list = snap.documents
                .map { d ->
                    LeaderboardEntry(
                        uid = d.id,
                        displayName = d.getString("displayName") ?: "Spieler",
                        score = d.getLong("score") ?: 0L,
                        wins = d.getLong("wins") ?: 0L
                    )
                }
                .sortedByDescending { it.score }
                .take(limit)
                .mapIndexed { index, e -> e.copy(rank = index + 1) }

            if (list.isEmpty()) {
                val local = loadLocal(difficulty)
                if (local != null) {
                    return listOf(local) to "Noch keine Online-Einträge — dein lokaler Score"
                }
                return emptyList<LeaderboardEntry>() to null
            }
            Log.i(TAG, "fetchTop fallback OK ${difficulty.name} n=${list.size}")
            list to null
        } catch (e: Exception) {
            Log.e(TAG, "fetchTop FAILED ${difficulty.name}", e)
            val local = loadLocal(difficulty)?.let { listOf(it) } ?: emptyList()
            local to (e.message ?: "Laden fehlgeschlagen")
        }
    }

    suspend fun myScore(difficulty: Difficulty): LeaderboardEntry? {
        val local = loadLocal(difficulty)
        val firestore = db() ?: return local
        val playerId = ensurePlayerId()
        return try {
            val doc = firestore
                .collection(COLLECTION)
                .document(difficulty.name)
                .collection("scores")
                .document(playerId)
                .get()
                .await()
            if (!doc.exists()) return local
            val cloud = LeaderboardEntry(
                uid = doc.id,
                displayName = doc.getString("displayName") ?: getDisplayName(),
                score = doc.getLong("score") ?: 0L,
                wins = doc.getLong("wins") ?: 0L
            )
            // Prefer higher score
            if (local != null && local.score > cloud.score) local else cloud
        } catch (e: Exception) {
            Log.w(TAG, "myScore failed", e)
            local
        }
    }

    companion object {
        private const val TAG = "PingPongLeaderboard"
        private const val COLLECTION = "pingpong_leaderboard"
        private const val KEY_PLAYER_ID = "player_id"
        private const val KEY_DISPLAY_NAME = "display_name"

        @Volatile
        private var instance: LeaderboardRepository? = null

        fun getInstance(context: Context): LeaderboardRepository {
            return instance ?: synchronized(this) {
                instance ?: LeaderboardRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
