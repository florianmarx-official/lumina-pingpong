package com.example.pingpong

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.games.AuthenticationResult
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.playergameevent.PlayerGameEvent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Google Play Games Services v2: silent/interactive sign-in, achievements, leaderboards.
 * Gracefully no-ops when [R.string.game_services_project_id] is not configured yet.
 */
class PlayGamesRepository private constructor(
    private val appContext: Context
) {
    @Volatile
    private var signedIn: Boolean = false

    fun isConfigured(): Boolean {
        val id = appContext.getString(R.string.game_services_project_id).trim()
        return id.isNotEmpty() && id != "0" && id.all { it.isDigit() } && id.length >= 6
    }

    fun isSignedIn(): Boolean = signedIn

    fun initializeSdk() {
        if (!isConfigured()) {
            Log.i(TAG, "Play Games not configured (project id missing) — skip init")
            return
        }
        try {
            PlayGamesSdk.initialize(appContext)
            Log.i(TAG, "PlayGamesSdk.initialize OK")
        } catch (e: Exception) {
            Log.w(TAG, "PlayGamesSdk.initialize failed", e)
        }
    }

    private fun validId(resId: Int): String? {
        return try {
            val v = appContext.getString(resId).trim()
            if (v.isEmpty() || v == "REPLACE_ME" || v == "0") null else v
        } catch (_: Exception) {
            null
        }
    }

    suspend fun refreshAuth(activity: Activity): Boolean {
        if (!isConfigured()) {
            signedIn = false
            return false
        }
        return try {
            val client = PlayGames.getGamesSignInClient(activity)
            val auth = awaitTask(client.isAuthenticated)
            signedIn = auth != null && auth.isAuthenticated
            Log.i(TAG, "isAuthenticated=$signedIn")
            signedIn
        } catch (e: Exception) {
            Log.w(TAG, "refreshAuth failed", e)
            signedIn = false
            false
        }
    }

    /**
     * Interactive Play Games sign-in (shows account UI if needed).
     */
    suspend fun signIn(activity: Activity): Boolean {
        if (!isConfigured()) return false
        return try {
            val client = PlayGames.getGamesSignInClient(activity)
            val result: AuthenticationResult? = awaitTask(client.signIn())
            signedIn = result != null && result.isAuthenticated
            Log.i(TAG, "signIn result=$signedIn")
            signedIn
        } catch (e: Exception) {
            Log.w(TAG, "signIn failed", e)
            signedIn = false
            false
        }
    }

    /**
     * After a finished match: submit scores + unlock/increment achievements.
     * Safe to call when offline / not signed in / IDs not set.
     */
    fun onMatchFinished(
        activity: Activity,
        difficulty: Difficulty?,
        humanWon1p: Boolean,
        isTwoPlayer: Boolean,
        pointsGained: Int,
        totalScoreForDifficulty: Long?,
        leftScore: Int = 0,
        rightScore: Int = 0,
        rallyCount: Int = 0,
        durationSeconds: Long = 0L,
        lifetimePoints: Long = 0L
    ) {
        if (!isConfigured() || !signedIn) {
            Log.d(TAG, "onMatchFinished skip configured=${isConfigured()} signedIn=$signedIn")
            return
        }

        recordGameStats(
            activity = activity,
            difficulty = difficulty,
            humanWon1p = humanWon1p,
            isTwoPlayer = isTwoPlayer,
            leftScore = leftScore,
            rightScore = rightScore,
            rallyCount = rallyCount,
            durationSeconds = durationSeconds,
            lifetimePoints = lifetimePoints
        )

        try {
            val achievements = PlayGames.getAchievementsClient(activity)
            val leaderboards = PlayGames.getLeaderboardsClient(activity)

            if (humanWon1p && difficulty != null) {
                validId(R.string.achievement_first_win)?.let {
                    achievements.unlock(it)
                }
                val diffAch = when (difficulty) {
                    Difficulty.EASY -> R.string.achievement_win_easy
                    Difficulty.MEDIUM -> R.string.achievement_win_medium
                    Difficulty.HARD -> R.string.achievement_win_hard
                    Difficulty.VERY_HARD -> R.string.achievement_win_very_hard
                    Difficulty.EXTREME -> R.string.achievement_win_extreme
                    Difficulty.IMPOSSIBLE -> R.string.achievement_win_impossible
                }
                validId(diffAch)?.let { achievements.unlock(it) }

                validId(R.string.achievement_wins_10)?.let { achievements.increment(it, 1) }
                validId(R.string.achievement_wins_50)?.let { achievements.increment(it, 1) }

                val boardId = when (difficulty) {
                    Difficulty.EASY -> R.string.leaderboard_easy
                    Difficulty.MEDIUM -> R.string.leaderboard_medium
                    Difficulty.HARD -> R.string.leaderboard_hard
                    Difficulty.VERY_HARD -> R.string.leaderboard_very_hard
                    Difficulty.EXTREME -> R.string.leaderboard_extreme
                    Difficulty.IMPOSSIBLE -> R.string.leaderboard_impossible
                }
                val score = totalScoreForDifficulty
                    ?: pointsGained.toLong().coerceAtLeast(0L)
                validId(boardId)?.let {
                    leaderboards.submitScore(it, score)
                    Log.i(TAG, "submitScore ${difficulty.name}=$score")
                }
                validId(R.string.leaderboard_overall)?.let {
                    // Overall: same cumulative points as difficulty board if only one path;
                    // still submit current difficulty total as a best-effort overall bump.
                    leaderboards.submitScore(it, score)
                }
            }

            if (isTwoPlayer) {
                validId(R.string.achievement_two_player)?.let { achievements.unlock(it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "onMatchFinished failed", e)
        }
    }

    /**
     * Level Up Game Stats: one repetitive match event plus the progression event.
     * Schema must match the events declared in Play Console.
     */
    private fun recordGameStats(
        activity: Activity,
        difficulty: Difficulty?,
        humanWon1p: Boolean,
        isTwoPlayer: Boolean,
        leftScore: Int,
        rightScore: Int,
        rallyCount: Int,
        durationSeconds: Long,
        lifetimePoints: Long
    ) {
        try {
            val pointsScored = if (isTwoPlayer) 0 else leftScore.coerceAtLeast(0)
            val rank = when (difficulty) {
                Difficulty.EASY -> 1L
                Difficulty.MEDIUM -> 2L
                Difficulty.HARD -> 3L
                Difficulty.VERY_HARD -> 4L
                Difficulty.EXTREME -> 5L
                Difficulty.IMPOSSIBLE -> 6L
                null -> 0L
            }
            val match = PlayerGameEvent.Builder("matchFinished")
                .addProperty("pointsScored", pointsScored.toLong())
                .addProperty("isWinner", humanWon1p)
                .addProperty("difficultyRank", rank)
                .addProperty("rallyCount", rallyCount.coerceAtLeast(0).toLong())
                .addProperty("durationSeconds", durationSeconds.coerceAtLeast(0L))
                .addProperty("gameMode", if (isTwoPlayer) "two_player" else "one_player")
                .build()
            val progress = PlayerGameEvent.Builder("progressUpdate")
                .addProperty("currentProgress", lifetimePoints.coerceAtLeast(0L))
                .build()
            val stats = PlayGames.getGameStatsClient(activity)
            stats.recordEvents(listOf(match, progress))
            stats.requestEventsUpload()
            Log.i(
                TAG,
                "gameStats match points=$pointsScored win=$humanWon1p rallies=$rallyCount progress=$lifetimePoints right=$rightScore"
            )
        } catch (e: Exception) {
            Log.w(TAG, "recordGameStats failed", e)
        }
    }

    fun showAchievements(activity: Activity) {
        if (!isConfigured()) return
        try {
            PlayGames.getAchievementsClient(activity)
                .achievementsIntent
                .addOnSuccessListener { intent: Intent ->
                    activity.startActivityForResult(intent, RC_ACHIEVEMENTS)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "showAchievements failed", e)
                }
        } catch (e: Exception) {
            Log.w(TAG, "showAchievements error", e)
        }
    }

    fun showLeaderboards(activity: Activity) {
        if (!isConfigured()) return
        try {
            PlayGames.getLeaderboardsClient(activity)
                .allLeaderboardsIntent
                .addOnSuccessListener { intent: Intent ->
                    activity.startActivityForResult(intent, RC_LEADERBOARDS)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "showLeaderboards failed", e)
                }
        } catch (e: Exception) {
            Log.w(TAG, "showLeaderboards error", e)
        }
    }

    fun showLeaderboard(activity: Activity, difficulty: Difficulty) {
        if (!isConfigured()) return
        val res = when (difficulty) {
            Difficulty.EASY -> R.string.leaderboard_easy
            Difficulty.MEDIUM -> R.string.leaderboard_medium
            Difficulty.HARD -> R.string.leaderboard_hard
            Difficulty.VERY_HARD -> R.string.leaderboard_very_hard
            Difficulty.EXTREME -> R.string.leaderboard_extreme
            Difficulty.IMPOSSIBLE -> R.string.leaderboard_impossible
        }
        val id = validId(res) ?: return
        try {
            PlayGames.getLeaderboardsClient(activity)
                .getLeaderboardIntent(id)
                .addOnSuccessListener { intent: Intent ->
                    activity.startActivityForResult(intent, RC_LEADERBOARDS)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "showLeaderboard failed", e)
                }
        } catch (e: Exception) {
            Log.w(TAG, "showLeaderboard error", e)
        }
    }

    private suspend fun <T> awaitTask(task: com.google.android.gms.tasks.Task<T>): T? =
        suspendCancellableCoroutine { cont ->
            task.addOnCompleteListener { t ->
                if (!cont.isActive) return@addOnCompleteListener
                if (t.isSuccessful) cont.resume(t.result)
                else {
                    Log.w(TAG, "Task failed", t.exception)
                    cont.resume(null)
                }
            }
        }

    companion object {
        private const val TAG = "PlayGamesRepo"
        const val RC_ACHIEVEMENTS = 9002
        const val RC_LEADERBOARDS = 9003

        @Volatile
        private var instance: PlayGamesRepository? = null

        fun getInstance(context: Context): PlayGamesRepository {
            return instance ?: synchronized(this) {
                instance ?: PlayGamesRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
