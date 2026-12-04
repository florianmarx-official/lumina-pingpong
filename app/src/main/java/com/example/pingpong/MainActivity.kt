package com.example.pingpong

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class GameMode {
    ONE_PLAYER,
    TWO_PLAYER
}

enum class Difficulty(
    val label: String,
    val aiSpeed: Float,
    /** Basis-Balltempo (1.0 = normal). Deutlich gestaffelt. */
    val speedMultiplier: Float,
    val paddleSizeFactor: Float,
    val winPoints: Int,
    val iconRes: Int
) {
    // aiSpeed, ballSpeed, paddleSize, points
    // Einfach: langsam, großer Schläger, träge KI — zum Lernen
    EASY("Einfach", 1.4f, 0.62f, 1.45f, 5, R.drawable.ic_diff_easy),
    MEDIUM("Mittel", 3.8f, 1.05f, 1.10f, 12, R.drawable.ic_diff_medium),
    HARD("Schwer", 5.5f, 1.40f, 0.92f, 25, R.drawable.ic_diff_hard),
    VERY_HARD("Sehr schwer", 7.0f, 1.80f, 0.78f, 40, R.drawable.ic_diff_very_hard),
    EXTREME("Extrem schwer", 8.8f, 2.25f, 0.66f, 65, R.drawable.ic_diff_extreme),
    IMPOSSIBLE("Unmöglich", 11.0f, 2.85f, 0.55f, 100, R.drawable.ic_diff_impossible)
}

data class Player(
    val name: String,
    val wins: Int = 0,
    val points: Int = 0
) {
    fun withWin(difficulty: Difficulty? = null, isTwoPlayerWin: Boolean = false): Player {
        val pointsGained = when {
            isTwoPlayerWin -> 8
            difficulty != null -> difficulty.winPoints
            else -> 8
        }
        return copy(wins = wins + 1, points = points + pointsGained)
    }
}

object RankingManager {
    private const val PREFS_NAME = "pingpong_ranking"
    private const val KEY_PLAYERS = "players"

    fun loadPlayers(context: Context): List<Player> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_PLAYERS, null) ?: return getDefaultPlayers()

        return saved.split(";;").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) {
                Player(
                    name = parts[0],
                    wins = parts[1].toIntOrNull() ?: 0,
                    points = parts[2].toIntOrNull() ?: 0
                )
            } else null
        }
    }

    fun savePlayers(context: Context, players: List<Player>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = players.joinToString(";;") { "${it.name}|${it.wins}|${it.points}" }
        prefs.edit().putString(KEY_PLAYERS, serialized).apply()
    }

    private fun getDefaultPlayers(): List<Player> {
        return listOf(
            Player("Du", 0, 0),
            Player("Gegner", 0, 0),
            Player("Alex", 0, 0),
            Player("Sam", 0, 0)
        )
    }

    fun awardPoints(context: Context, playerName: String, difficulty: Difficulty? = null, isTwoPlayer: Boolean = false) {
        val currentPlayers = loadPlayers(context).toMutableList()
        val index = currentPlayers.indexOfFirst { it.name == playerName }
        if (index != -1) {
            currentPlayers[index] = currentPlayers[index].withWin(difficulty, isTwoPlayer)
            savePlayers(context, currentPlayers)
        } else {
            val newPlayer = Player(playerName).withWin(difficulty, isTwoPlayer)
            currentPlayers.add(newPlayer)
            savePlayers(context, currentPlayers)
        }
    }
}

class GameState {
    var width: Float = 0f
    var height: Float = 0f

    var ballX: Float = 0f
    var ballY: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f

    var leftPaddleY: Float = 0.5f
    var rightPaddleY: Float = 0.5f

    var leftScore: Int = 0
    var rightScore: Int = 0

    var isPaused: Boolean = false
    var winner: String? = null

    var rallyCount: Int = 0
    var lastHitTime: Long = 0L
    var matchStartedAt: Long = 0L

    var difficulty: Difficulty = Difficulty.MEDIUM

    /** Ereignisse fuer Ton/Vibration (optional, vom UI gesetzt). */
    var onPaddleHit: (() -> Unit)? = null
    var onWallBounce: (() -> Unit)? = null
    var onPointScored: (() -> Unit)? = null

    /** Basis-Horizontaltempo (px/s) vor Schwierigkeits-Multiplikator */
    private val baseSpeed = 560f
    private val paddleHeightFactor = 0.20f
    private val paddleWidth = 14f
    private val ballRadius = 9f
    private val winScore = 11

    private fun maxBallSpeed(): Float {
        // Höhere Stufen erlauben höhere Endgeschwindigkeiten
        return 720f * difficulty.speedMultiplier + 100f
    }

    private fun maxVy(): Float = 380f * difficulty.speedMultiplier + 140f

    fun resetForNewGame(w: Float, h: Float, newDifficulty: Difficulty) {
        width = w
        height = h
        difficulty = newDifficulty
        leftScore = 0
        rightScore = 0
        winner = null
        isPaused = false
        rallyCount = 0
        matchStartedAt = System.currentTimeMillis()
        resetBall(serveToRight = Random.nextBoolean())
    }

    fun resetBall(serveToRight: Boolean) {
        ballX = width / 2f
        ballY = height / 2f + Random.nextFloat() * 60f - 30f

        // Startgeschwindigkeit skaliert mit Schwierigkeit (deutlich schneller)
        val speed = (baseSpeed + rallyCount * 14f) * difficulty.speedMultiplier
        vx = if (serveToRight) speed else -speed
        val maxStartVy = 140f * difficulty.speedMultiplier + 60f
        vy = Random.nextFloat() * (maxStartVy * 2f) - maxStartVy

        // Mindest-Vertikal, damit der Ball nicht flach läuft
        val minVy = 70f * difficulty.speedMultiplier
        if (abs(vy) < minVy) vy = if (vy >= 0) minVy else -minVy
    }

    fun update(dt: Float, mode: GameMode) {
        if (width <= 0f || height <= 0f || isPaused || winner != null) return

        val paddleH = height * paddleHeightFactor * difficulty.paddleSizeFactor
        val leftPaddleX = 42f
        val rightPaddleX = width - 42f - paddleWidth

        // --- AI (only in ONE_PLAYER) ---
        if (mode == GameMode.ONE_PLAYER) {
            // Auf Einfach: KI reagiert träge und verfehlt eher (leichte „Fehler“)
            val error = if (difficulty == Difficulty.EASY) {
                (Random.nextFloat() - 0.5f) * 0.12f
            } else {
                0f
            }
            val targetNorm = (ballY / height + error).coerceIn(0.08f, 0.92f)
            val baseAi = difficulty.aiSpeed
            // Auf Einfach kaum Rally-Boost für die KI
            val rallyAi = if (difficulty == Difficulty.EASY) {
                min(rallyCount / 12f, 0.8f)
            } else {
                min(rallyCount / 5f, 4.0f) * difficulty.speedMultiplier
            }
            val aiSpeed = baseAi + rallyAi
            rightPaddleY = rightPaddleY + (targetNorm - rightPaddleY) * aiSpeed * dt
            rightPaddleY = rightPaddleY.coerceIn(0.06f, 0.94f)
        }

        // --- Move ball ---
        // Rally-Boost auf Einfach schwächer
        val rallyCap = if (difficulty == Difficulty.EASY) 0.18f else 0.45f
        val rallyRate = if (difficulty == Difficulty.EASY) 0.008f else 0.018f
        val moveMul = 1.02f + min(rallyCount * rallyRate, rallyCap)
        ballX += vx * dt * moveMul
        ballY += vy * dt * moveMul

        // Top / Bottom wall bounce
        if (ballY - ballRadius < 0f) {
            ballY = ballRadius
            vy = -vy * 0.995f
            onWallBounce?.invoke()
        } else if (ballY + ballRadius > height) {
            ballY = height - ballRadius
            vy = -vy * 0.995f
            onWallBounce?.invoke()
        }

        val hitBoost = 1.055f + (difficulty.speedMultiplier - 1f) * 0.025f
        val vyKick = 280f + 100f * difficulty.speedMultiplier
        val vyLimit = maxVy()

        // --- Left paddle collision ---
        val leftPaddleCenter = leftPaddleY * height
        if (ballX - ballRadius < leftPaddleX + paddleWidth &&
            ballX + ballRadius > leftPaddleX &&
            ballY > leftPaddleCenter - paddleH / 2 &&
            ballY < leftPaddleCenter + paddleH / 2
        ) {
            ballX = leftPaddleX + paddleWidth + ballRadius + 1f
            vx = abs(vx) * hitBoost
            // Cap horizontal speed
            val cap = maxBallSpeed()
            if (vx > cap) vx = cap
            val hitOffset = (ballY - leftPaddleCenter) / (paddleH / 2f)
            vy += hitOffset * vyKick
            vy = vy.coerceIn(-vyLimit, vyLimit)
            rallyCount++
            lastHitTime = System.currentTimeMillis()
            onPaddleHit?.invoke()
        }

        // --- Right paddle collision ---
        val rightPaddleCenter = rightPaddleY * height
        if (ballX + ballRadius > rightPaddleX &&
            ballX - ballRadius < rightPaddleX + paddleWidth &&
            ballY > rightPaddleCenter - paddleH / 2 &&
            ballY < rightPaddleCenter + paddleH / 2
        ) {
            ballX = rightPaddleX - ballRadius - 1f
            vx = -abs(vx) * hitBoost
            val cap = maxBallSpeed()
            if (abs(vx) > cap) vx = -cap
            val hitOffset = (ballY - rightPaddleCenter) / (paddleH / 2f)
            vy += hitOffset * vyKick
            vy = vy.coerceIn(-vyLimit, vyLimit)
            rallyCount++
            lastHitTime = System.currentTimeMillis()
            onPaddleHit?.invoke()
        }

        // --- Scoring ---
        if (ballX < 0f) {
            rightScore++
            onPointScored?.invoke()
            checkWin()
            if (winner == null) resetBall(serveToRight = true)
        } else if (ballX > width) {
            leftScore++
            onPointScored?.invoke()
            checkWin()
            if (winner == null) resetBall(serveToRight = false)
        }
    }

    private fun checkWin() {
        if (winner != null) return
        val lead = abs(leftScore - rightScore)
        if ((leftScore >= winScore || rightScore >= winScore) && lead >= 2) {
            winner = if (leftScore > rightScore) "left" else "right"
        } else if (leftScore >= winScore + 4 || rightScore >= winScore + 4) {
            // Safety cap
            winner = if (leftScore > rightScore) "left" else "right"
        }
    }

    fun getPaddleHeight(): Float = height * paddleHeightFactor
    fun getPaddleWidth(): Float = paddleWidth
    fun getBallRadius(): Float = ballRadius
    fun getLeftPaddleX(): Float = 42f
    fun getRightPaddleX(): Float = width - 42f - paddleWidth

    fun matchDurationSeconds(): Long {
        if (matchStartedAt <= 0L) return 0L
        return ((System.currentTimeMillis() - matchStartedAt) / 1000L).coerceAtLeast(0L)
    }
}

class HapticAndSound(private val context: Context) {
    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 70)
    } catch (e: RuntimeException) {
        null
    }
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: RuntimeException) {
        null
    }
    private var lastWallToneMs = 0L

    private fun tone(type: Int, ms: Int) {
        try { toneGen?.startTone(type, ms) } catch (_: RuntimeException) { }
    }

    fun hitPaddle() {
        tone(ToneGenerator.TONE_PROP_BEEP, 35)
        vibrate(18)
    }

    fun wallBounce() {
        // Nicht öfter als alle 60 ms, damit nichts knattert
        val now = System.currentTimeMillis()
        if (now - lastWallToneMs < 60) return
        lastWallToneMs = now
        tone(ToneGenerator.TONE_CDMA_KEYPAD_VOLUME_KEY_LITE, 22)
    }

    fun scorePoint() {
        tone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 120)
        vibrate(35)
    }

    private fun vibrate(millis: Long) {
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(millis)
            }
        } catch (_: RuntimeException) { }
    }

    fun release() {
        try { toneGen?.release() } catch (_: RuntimeException) { }
    }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        // Randlos, helle System-Icons auf dunkler Expressive-Fläche
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            LuminaTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PingPongApp()
                }
            }
        }
    }
}

private const val URL_PRIVACY = "https://lumina-sudoku-80585.web.app/pingpong.html"
private const val URL_TERMS = "https://lumina-sudoku-80585.web.app/pingpong-terms.html"
private const val PREFS_APP = "pingpong_app_ui"
private const val KEY_TUTORIAL_SEEN = "tutorial_seen"

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "Link konnte nicht geöffnet werden", Toast.LENGTH_SHORT).show()
    }
}

private fun openPlayStoreListing(context: Context) {
    val pkg = context.packageName
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        )
    } catch (_: Exception) {
        openUrl(context, "https://play.google.com/store/apps/details?id=$pkg")
    }
}

@Composable
fun PingPongApp() {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val scope = rememberCoroutineScope()
    val leaderboard = remember { LeaderboardRepository.getInstance(context) }
    val authRepo = remember { AuthRepository.getInstance(context) }
    val appPrefs = remember {
        context.getSharedPreferences(PREFS_APP, Context.MODE_PRIVATE)
    }
    var authState by remember { mutableStateOf(authRepo.currentState()) }
    var authBusy by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf("menu") } // menu | game | ranking | highscores | settings
    var mode by remember { mutableStateOf(GameMode.ONE_PLAYER) }
    var difficulty by remember { mutableStateOf(Difficulty.EASY) }
    var player1 by remember { mutableStateOf(leaderboard.getDisplayName().ifBlank { "Du" }) }
    var player2 by remember { mutableStateOf("Gegner") }

    var showPlayerDialog by remember { mutableStateOf(false) }
    var pendingMode by remember { mutableStateOf(GameMode.ONE_PLAYER) }
    var pendingDifficulty by remember { mutableStateOf(Difficulty.EASY) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showTutorial by remember {
        mutableStateOf(!appPrefs.getBoolean(KEY_TUTORIAL_SEEN, false))
    }

    fun startGame(selectedMode: GameMode, selectedDifficulty: Difficulty) {
        mode = selectedMode
        difficulty = selectedDifficulty
        if (selectedMode == GameMode.ONE_PLAYER) {
            // Auto: angemeldeter Name bleibt, kein erneutes Login
            val name = authRepo.currentState().displayName
                ?.takeIf { it.isNotBlank() }
                ?: leaderboard.getDisplayName().ifBlank { "Du" }
            player1 = name
            player2 = "KI"
            leaderboard.setDisplayName(name)
            screen = "game"
        } else {
            pendingMode = selectedMode
            pendingDifficulty = selectedDifficulty
            showPlayerDialog = true
        }
    }

    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        scope.launch {
            authBusy = true
            val res = authRepo.finishGoogleSignIn(result.data)
            authBusy = false
            res.onSuccess { user ->
                authState = authRepo.currentState()
                val name = user.displayName?.takeIf { it.isNotBlank() } ?: "Spieler"
                leaderboard.setDisplayName(name)
                player1 = name
                Toast.makeText(context, "Angemeldet als $name", Toast.LENGTH_SHORT).show()
            }.onFailure { e ->
                Toast.makeText(
                    context,
                    e.message ?: "Google-Anmeldung fehlgeschlagen",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val playGames = remember { PlayGamesRepository.getInstance(context) }
    var pgsSignedIn by remember { mutableStateOf(false) }
    var pgsConfigured by remember { mutableStateOf(playGames.isConfigured()) }

    LaunchedEffect(Unit) {
        // Session wiederherstellen: Google bleibt angemeldet, sonst anonym
        authRepo.ensureSignedIn()
        authState = authRepo.currentState()
        val restored = authState.displayName?.takeIf { it.isNotBlank() }
        if (restored != null) {
            leaderboard.setDisplayName(restored)
            player1 = restored
        }
        // Play Games Services: stilles Sign-In (wenn Project-ID gesetzt)
        pgsConfigured = playGames.isConfigured()
        if (pgsConfigured) {
            pgsSignedIn = playGames.refreshAuth(activity)
            if (!pgsSignedIn) {
                // Ein Versuch interaktiv (User kann abbrechen)
                pgsSignedIn = playGames.signIn(activity)
            }
        }
    }

    // System-Zurück: Unterseiten → Menü; Menü → Exit-Dialog
    BackHandler(enabled = true) {
        when (screen) {
            "game", "ranking", "highscores", "settings" -> screen = "menu"
            else -> {
                if (showPlayerDialog) {
                    showPlayerDialog = false
                } else if (showTutorial) {
                    showTutorial = false
                    appPrefs.edit().putBoolean(KEY_TUTORIAL_SEEN, true).apply()
                } else {
                    showExitDialog = true
                }
            }
        }
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            fadeIn(expressiveSpring()).togetherWith(fadeOut(expressiveSpring()))
        },
        label = "screen",
    ) { destination ->
    when (destination) {
        "menu" -> MenuScreen(
            selectedDifficulty = difficulty,
            onDifficultySelected = { difficulty = it },
            onStart = { selectedMode, selectedDifficulty ->
                startGame(selectedMode, selectedDifficulty)
            },
            onOpenRanking = { screen = "ranking" },
            onOpenHighscores = { screen = "highscores" },
            onOpenSettings = { screen = "settings" },
            onShowTutorial = { showTutorial = true },
            authState = authState,
            authBusy = authBusy,
            onGoogleSignIn = {
                try {
                    authBusy = true
                    googleLauncher.launch(authRepo.googleSignInIntent(activity))
                } catch (e: Exception) {
                    authBusy = false
                    Toast.makeText(context, e.message ?: "Login-Fehler", Toast.LENGTH_LONG).show()
                }
            },
            onSignOut = {
                authRepo.signOut()
                authState = authRepo.currentState()
                scope.launch {
                    authRepo.ensureSignedIn()
                    authState = authRepo.currentState()
                }
                Toast.makeText(context, "Abgemeldet", Toast.LENGTH_SHORT).show()
            },
            pgsConfigured = pgsConfigured,
            pgsSignedIn = pgsSignedIn,
            onPlayGamesSignIn = {
                scope.launch {
                    val ok = playGames.signIn(activity)
                    pgsSignedIn = ok
                    Toast.makeText(
                        context,
                        if (ok) "Play Games verbunden" else "Play Games: Anmeldung fehlgeschlagen (IDs / Tester prüfen)",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onShowPlayAchievements = {
                if (!pgsConfigured) {
                    Toast.makeText(context, "Play Games noch nicht in der Console eingerichtet", Toast.LENGTH_LONG).show()
                } else if (!pgsSignedIn) {
                    scope.launch {
                        pgsSignedIn = playGames.signIn(activity)
                        if (pgsSignedIn) playGames.showAchievements(activity)
                        else Toast.makeText(context, "Play Games Anmeldung nötig", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    playGames.showAchievements(activity)
                }
            },
            onShowPlayLeaderboards = {
                if (!pgsConfigured) {
                    Toast.makeText(context, "Play Games noch nicht in der Console eingerichtet", Toast.LENGTH_LONG).show()
                } else if (!pgsSignedIn) {
                    scope.launch {
                        pgsSignedIn = playGames.signIn(activity)
                        if (pgsSignedIn) playGames.showLeaderboards(activity)
                        else Toast.makeText(context, "Play Games Anmeldung nötig", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    playGames.showLeaderboards(activity)
                }
            }
        )

        "game" -> GameScreen(
            mode = mode,
            difficulty = difficulty,
            player1 = player1,
            player2 = player2,
            onScoreWin = { winnerName, diff, humanWon1p, leftScore, rightScore, rallyCount, durationSeconds ->
                fun lifetimePoints(): Long {
                    return RankingManager.loadPlayers(context)
                        .firstOrNull { it.name == player1 }
                        ?.points
                        ?.toLong()
                        ?: 0L
                }
                if (mode == GameMode.ONE_PLAYER && diff != null) {
                    RankingManager.awardPoints(context, winnerName, diff)
                    val lifetime = lifetimePoints()
                    if (humanWon1p) {
                        scope.launch {
                            val (score, err) = leaderboard.submitWin(
                                diff,
                                diff.winPoints,
                                winnerName
                            )
                            if (err != null) {
                                Toast.makeText(
                                    context,
                                    "Highscore: $err (lokal: ${score ?: 0})",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Online-Highscore: $score Punkte (${diff.label})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            if (!pgsSignedIn && pgsConfigured) {
                                pgsSignedIn = playGames.refreshAuth(activity)
                            }
                            playGames.onMatchFinished(
                                activity = activity,
                                difficulty = diff,
                                humanWon1p = true,
                                isTwoPlayer = false,
                                pointsGained = diff.winPoints,
                                totalScoreForDifficulty = score,
                                leftScore = leftScore,
                                rightScore = rightScore,
                                rallyCount = rallyCount,
                                durationSeconds = durationSeconds,
                                lifetimePoints = lifetime
                            )
                        }
                    } else {
                        playGames.onMatchFinished(
                            activity = activity,
                            difficulty = diff,
                            humanWon1p = false,
                            isTwoPlayer = false,
                            pointsGained = 0,
                            totalScoreForDifficulty = null,
                            leftScore = leftScore,
                            rightScore = rightScore,
                            rallyCount = rallyCount,
                            durationSeconds = durationSeconds,
                            lifetimePoints = lifetime
                        )
                    }
                } else if (mode == GameMode.TWO_PLAYER) {
                    RankingManager.awardPoints(context, winnerName, isTwoPlayer = true)
                    playGames.onMatchFinished(
                        activity = activity,
                        difficulty = null,
                        humanWon1p = false,
                        isTwoPlayer = true,
                        pointsGained = 8,
                        totalScoreForDifficulty = null,
                        leftScore = leftScore,
                        rightScore = rightScore,
                        rallyCount = rallyCount,
                        durationSeconds = durationSeconds,
                        lifetimePoints = lifetimePoints()
                    )
                }
            },
            onGameFinished = { screen = "menu" },
            onExitToMenu = { screen = "menu" }
        )

        "ranking" -> RankingScreen(
            onBack = { screen = "menu" }
        )

        "highscores" -> OnlineHighscoreScreen(
            onBack = { screen = "menu" }
        )

        "settings" -> SettingsScreen(
            onBack = { screen = "menu" },
            onOpenPrivacy = { openUrl(context, URL_PRIVACY) },
            onOpenTerms = { openUrl(context, URL_TERMS) },
            onRateApp = { openPlayStoreListing(context) },
            onShowTutorial = {
                showTutorial = true
                screen = "menu"
            }
        )
    }
    }

    if (showExitDialog) {
        LuminaDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("App beenden?") },
            text = { Text("Möchtest du Lumina PingPong wirklich schließen?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    activity.finish()
                }) {
                    Text("Beenden", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Weiter spielen")
                }
            }
        )
    }

    if (showTutorial) {
        TutorialDialog(
            onDismiss = {
                showTutorial = false
                appPrefs.edit().putBoolean(KEY_TUTORIAL_SEEN, true).apply()
            }
        )
    }

    if (showPlayerDialog) {
        PlayerSelectionDialog(
            mode = pendingMode,
            difficulty = pendingDifficulty,
            onConfirm = { p1, p2 ->
                player1 = p1
                player2 = p2
                mode = pendingMode
                difficulty = pendingDifficulty
                showPlayerDialog = false
                screen = "game"
            },
            onDismiss = {
                showPlayerDialog = false
            }
        )
    }
}

@Composable
fun MenuScreen(
    selectedDifficulty: Difficulty,
    onDifficultySelected: (Difficulty) -> Unit,
    onStart: (GameMode, Difficulty) -> Unit,
    onOpenRanking: () -> Unit,
    onOpenHighscores: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowTutorial: () -> Unit,
    authState: AuthState,
    authBusy: Boolean,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    pgsConfigured: Boolean = false,
    pgsSignedIn: Boolean = false,
    onPlayGamesSignIn: () -> Unit = {},
    onShowPlayAchievements: () -> Unit = {},
    onShowPlayLeaderboards: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.hero_home),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            scheme.background.copy(alpha = 0.92f),
                            scheme.background.copy(alpha = 0.78f),
                            scheme.background.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val wide = maxWidth >= 720.dp
            Column(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        MenuPrimaryPane(
                            modifier = Modifier.weight(0.92f),
                            authState = authState,
                            authBusy = authBusy,
                            onGoogleSignIn = onGoogleSignIn,
                            onSignOut = onSignOut,
                            selectedDifficulty = selectedDifficulty,
                            onStart = onStart
                        )
                        MenuSecondaryPane(
                            modifier = Modifier.weight(1.15f),
                            selectedDifficulty = selectedDifficulty,
                            onDifficultySelected = onDifficultySelected,
                            onOpenRanking = onOpenRanking,
                            onOpenHighscores = onOpenHighscores,
                            onOpenSettings = onOpenSettings,
                            onShowTutorial = onShowTutorial,
                            pgsConfigured = pgsConfigured,
                            pgsSignedIn = pgsSignedIn,
                            onPlayGamesSignIn = onPlayGamesSignIn,
                            onShowPlayAchievements = onShowPlayAchievements,
                            onShowPlayLeaderboards = onShowPlayLeaderboards
                        )
                    }
                } else {
                    MenuPrimaryPane(
                        authState = authState,
                        authBusy = authBusy,
                        onGoogleSignIn = onGoogleSignIn,
                        onSignOut = onSignOut,
                        selectedDifficulty = selectedDifficulty,
                        onStart = onStart
                    )
                    Spacer(Modifier.height(16.dp))
                    MenuSecondaryPane(
                        selectedDifficulty = selectedDifficulty,
                        onDifficultySelected = onDifficultySelected,
                        onOpenRanking = onOpenRanking,
                        onOpenHighscores = onOpenHighscores,
                        onOpenSettings = onOpenSettings,
                        onShowTutorial = onShowTutorial,
                        pgsConfigured = pgsConfigured,
                        pgsSignedIn = pgsSignedIn,
                        onPlayGamesSignIn = onPlayGamesSignIn,
                        onShowPlayAchievements = onShowPlayAchievements,
                        onShowPlayLeaderboards = onShowPlayLeaderboards
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuPrimaryPane(
    authState: AuthState,
    authBusy: Boolean,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    selectedDifficulty: Difficulty,
    onStart: (GameMode, Difficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Lumina PingPong",
            style = MaterialTheme.typography.headlineLarge,
            color = scheme.primary
        )
        Text(
            text = "6 Stufen  ·  Online-Highscores",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant
        )

        if (authState.isSignedIn && authState.provider == AuthProviderKind.GOOGLE) {
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer.copy(alpha = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = authState.displayName ?: authState.email ?: "Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TextButton(onClick = onSignOut, enabled = !authBusy) {
                        Text("Abmelden")
                    }
                }
            }
        } else {
            Button(
                onClick = onGoogleSignIn,
                enabled = !authBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF1F1F1F)
                )
            ) {
                if (authBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF1F1F1F)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    if (authBusy) "Anmeldung läuft" else "Mit Google anmelden",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Button(
            onClick = { onStart(GameMode.ONE_PLAYER, selectedDifficulty) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.secondary,
                contentColor = scheme.onSecondary
            )
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                "1 Spieler  ·  ${selectedDifficulty.label}",
                style = MaterialTheme.typography.titleMedium
            )
        }

        FilledTonalButton(
            onClick = { onStart(GameMode.TWO_PLAYER, selectedDifficulty) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer
            )
        ) {
            Text(
                "2 Spieler lokal",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Text(
            text = "Tippen oder ziehen bewegt den Schläger. Sieg bei 11 Punkten und 2 Vorsprung.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MenuSecondaryPane(
    selectedDifficulty: Difficulty,
    onDifficultySelected: (Difficulty) -> Unit,
    onOpenRanking: () -> Unit,
    onOpenHighscores: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowTutorial: () -> Unit,
    pgsConfigured: Boolean,
    pgsSignedIn: Boolean,
    onPlayGamesSignIn: () -> Unit,
    onShowPlayAchievements: () -> Unit,
    onShowPlayLeaderboards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Schwierigkeit",
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface
        )
        Difficulty.entries.chunked(3).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { diff ->
                    DifficultyCard(
                        diff = diff,
                        selected = diff == selectedDifficulty,
                        onClick = { onDifficultySelected(diff) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenHighscores,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = CircleShape
            ) {
                Text("Highscores", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onOpenRanking,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = CircleShape
            ) {
                Text("Spieler", maxLines = 1)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = CircleShape
            ) {
                Text("Einstellungen", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onShowTutorial,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = CircleShape
            ) {
                Text("Tutorial", maxLines = 1)
            }
        }

        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = scheme.surfaceContainer.copy(alpha = 0.86f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when {
                        pgsSignedIn -> "Play Games verbunden"
                        pgsConfigured -> "Play Games"
                        else -> "Play Games nach dem Console-Setup"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pgsSignedIn) scheme.primary else scheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onShowPlayAchievements,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape
                    ) {
                        Text("Erfolge", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onShowPlayLeaderboards,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape
                    ) {
                        Text("Bestenlisten", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pgsConfigured && !pgsSignedIn) {
                        OutlinedButton(
                            onClick = onPlayGamesSignIn,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CircleShape
                        ) {
                            Text("Anmelden", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DifficultyCard(
    diff: Difficulty,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outlineVariant,
                shape = shape
            )
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.9f))
            .clickable(onClick = onClick)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(diff.iconRes),
            contentDescription = diff.label,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = diff.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Text(
            text = "+${diff.winPoints}",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TutorialDialog(onDismiss: () -> Unit) {
    LuminaDialog(
        onDismissRequest = onDismiss,
        title = { Text("Willkommen bei Lumina PingPong") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1 Spieler: Du links, KI rechts. Tippe oder ziehe auf dem Feld.")
                Text("2 Spieler: Links und rechts steuern je einen Schläger.")
                Text("Sieg: zuerst 11 Punkte mit mindestens 2 Punkten Vorsprung.")
                Text("Online-Highscores zählen nur nach einem Sieg gegen die KI, je Stufe.")
                Text("Google-Anmeldung speichert deinen Namen für Highscores. Das ist optional.")
                Text("Unter Einstellungen findest du Datenschutz, AGB und die Bewertung.")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) {
                Text("Verstanden")
            }
        }
    )
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onRateApp: () -> Unit,
    onShowTutorial: () -> Unit
) {
    val context = LocalContext.current
    val version = appVersionName(context)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LuminaTopBar(title = "Einstellungen", onBack = onBack)
            SettingsRow(
                title = "Datenschutzerklärung",
                subtitle = "Wie wir Daten handhaben",
                icon = Icons.Filled.Lock,
                onClick = onOpenPrivacy
            )
            SettingsRow(
                title = "Nutzungsbedingungen",
                subtitle = "Regeln der App-Nutzung",
                icon = Icons.AutoMirrored.Filled.List,
                onClick = onOpenTerms
            )
            SettingsRow(
                title = "App bewerten",
                subtitle = "Im Play Store bewerten",
                icon = Icons.Filled.Star,
                onClick = onRateApp
            )
            SettingsRow(
                title = "Tutorial anzeigen",
                subtitle = "Steuerung und Regeln",
                icon = Icons.Filled.Info,
                onClick = onShowTutorial
            )
            Text(
                text = "Lumina PingPong ${if (version.isBlank()) "" else "· $version"}\nKontakt: florianmarx75@gmail.com",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 12.dp)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(subtitle) },
            leadingContent = {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = MaterialTheme.colorScheme.onSurface,
                supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

/**
 * Snapshot of everything the UI needs to draw.
 * MUST be Compose state so Canvas invalidates every frame
 * (plain GameState fields alone do not trigger redraw).
 */
private data class GameSnap(
    val seq: Int = 0,
    val ready: Boolean = false,
    val ballX: Float = 0f,
    val ballY: Float = 0f,
    val ballR: Float = 9f,
    val leftPaddleY: Float = 0.5f,
    val rightPaddleY: Float = 0.5f,
    val leftScore: Int = 0,
    val rightScore: Int = 0,
    val fieldW: Float = 0f,
    val fieldH: Float = 0f,
    val paddleH: Float = 0f,
    val paddleW: Float = 14f,
    val isPaused: Boolean = false,
    val winner: String? = null
)

@Composable
fun GameScreen(
    mode: GameMode,
    difficulty: Difficulty,
    player1: String,
    player2: String,
    onScoreWin: (
        winnerName: String,
        difficulty: Difficulty?,
        humanWon1p: Boolean,
        leftScore: Int,
        rightScore: Int,
        rallyCount: Int,
        durationSeconds: Long
    ) -> Unit,
    onGameFinished: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val gameState = remember { GameState() }
    val audio = remember { HapticAndSound(context) }
    gameState.onPaddleHit = { audio.hitPaddle() }
    gameState.onWallBounce = { audio.wallBounce() }
    gameState.onPointScored = { audio.scorePoint() }

    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }
    var snap by remember { mutableStateOf(GameSnap()) }
    // Prevent double-submit if winner stays set across frames
    var scoreSubmitted by remember { mutableStateOf(false) }

    fun publish() {
        val ready = gameState.width >= 32f && gameState.height >= 32f
        snap = GameSnap(
            seq = snap.seq + 1,
            ready = ready,
            ballX = gameState.ballX,
            ballY = gameState.ballY,
            ballR = gameState.getBallRadius(),
            leftPaddleY = gameState.leftPaddleY,
            rightPaddleY = gameState.rightPaddleY,
            leftScore = gameState.leftScore,
            rightScore = gameState.rightScore,
            fieldW = gameState.width,
            fieldH = gameState.height,
            paddleH = if (ready) {
                gameState.getPaddleHeight() * gameState.difficulty.paddleSizeFactor
            } else {
                0f
            },
            paddleW = gameState.getPaddleWidth(),
            isPaused = gameState.isPaused,
            winner = gameState.winner
        )
    }

    fun ensureReady(w: Float, h: Float) {
        if (w < 32f || h < 32f) return
        canvasW = w
        canvasH = h
        if (gameState.width < 32f || gameState.height < 32f) {
            gameState.resetForNewGame(w, h, difficulty)
            publish()
        } else if (abs(gameState.width - w) > 2f || abs(gameState.height - h) > 2f) {
            gameState.width = w
            gameState.height = h
            publish()
        }
    }

    fun hardReset() {
        val w = if (canvasW >= 32f) canvasW else gameState.width
        val h = if (canvasH >= 32f) canvasH else gameState.height
        if (w >= 32f && h >= 32f) {
            gameState.resetForNewGame(w, h, difficulty)
            scoreSubmitted = false
            publish()
        }
    }

    // Submit highscore the moment a winner is decided
    LaunchedEffect(snap.winner, snap.seq) {
        val w = snap.winner ?: return@LaunchedEffect
        if (scoreSubmitted) return@LaunchedEffect
        scoreSubmitted = true
        val isLeft = w == "left"
        val winnerName = if (isLeft) player1 else player2
        val humanWon1p = mode == GameMode.ONE_PLAYER && isLeft
        onScoreWin(
            winnerName,
            if (mode == GameMode.ONE_PLAYER) difficulty else null,
            humanWon1p,
            snap.leftScore,
            snap.rightScore,
            gameState.rallyCount,
            gameState.matchDurationSeconds()
        )
    }

    LaunchedEffect(mode, difficulty) {
        scoreSubmitted = false
        if (canvasW >= 32f && canvasH >= 32f) {
            gameState.resetForNewGame(canvasW, canvasH, difficulty)
            publish()
        }
        var lastNs = System.nanoTime()
        while (true) {
            delay(16L)
            val now = System.nanoTime()
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.008f, 0.05f)
            lastNs = now

            if (canvasW >= 32f && canvasH >= 32f && gameState.width < 32f) {
                gameState.resetForNewGame(canvasW, canvasH, difficulty)
            }
            if (gameState.width >= 32f && !gameState.isPaused && gameState.winner == null) {
                gameState.update(dt, mode)
            }
            // Always publish so Canvas redraws (Compose state, not plain fields)
            publish()
        }
    }

    DisposableEffect(Unit) {
        onDispose { audio.release() }
    }

    // Read snap in composition — this is what invalidates Canvas each frame
    val s = snap

    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${s.leftScore}",
                style = MaterialTheme.typography.displaySmall,
                fontFamily = FontFamily.Monospace,
                color = scheme.secondary
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (mode == GameMode.ONE_PLAYER) "1 Spieler · KI" else "2 Spieler",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary
                )
                Text(
                    text = difficulty.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Text(
                text = "${s.rightScore}",
                style = MaterialTheme.typography.displaySmall,
                fontFamily = FontFamily.Monospace,
                color = scheme.tertiary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { sz ->
                    ensureReady(sz.width.toFloat(), sz.height.toFloat())
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    // seq in graphicsLayer forces draw invalidation without restarting gestures
                    .graphicsLayer { alpha = 0.999f + (s.seq % 2) * 0.001f }
                    .pointerInput(mode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            run {
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                ensureReady(w, h)
                                val normY = (down.position.y / h).coerceIn(0.06f, 0.94f)
                                if (mode == GameMode.ONE_PLAYER) {
                                    // Ganzes Feld = linker Schläger
                                    gameState.leftPaddleY = normY
                                } else if (down.position.x < w * 0.5f) {
                                    gameState.leftPaddleY = normY
                                } else {
                                    gameState.rightPaddleY = normY
                                }
                                publish()
                            }
                            do {
                                val event = awaitPointerEvent()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                event.changes.forEach { change ->
                                    if (change.pressed) {
                                        change.consume()
                                        val normY =
                                            (change.position.y / h).coerceIn(0.06f, 0.94f)
                                        if (mode == GameMode.ONE_PLAYER) {
                                            gameState.leftPaddleY = normY
                                        } else if (change.position.x < w * 0.5f) {
                                            gameState.leftPaddleY = normY
                                        } else {
                                            gameState.rightPaddleY = normY
                                        }
                                        publish()
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                // Draw ONLY from snapshot `s` (compose state)
                if (s.ready) {
                    drawGameFieldFromSnap(this, s)
                } else {
                    drawRect(Color(0xFF111111))
                }
            }

            if (!s.ready) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = scheme.primary)
                    Text(
                        text = "Spielfeld wird vorbereitet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            if (s.isPaused && s.winner == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.background.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = scheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Pause",
                            style = MaterialTheme.typography.headlineLarge,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 36.dp, vertical = 20.dp)
                        )
                    }
                }
            }

            if (s.winner != null) {
                val isLeftWinner = s.winner == "left"
                val winnerName = if (isLeftWinner) player1 else player2
                val winColor = if (isLeftWinner) scheme.secondary else scheme.tertiary
                val humanWon1p = mode == GameMode.ONE_PLAYER && isLeftWinner
                val pointsText = if (mode == GameMode.ONE_PLAYER) {
                    if (humanWon1p) "+${difficulty.winPoints} Punkte online"
                    else "Die KI gewinnt. Keine Online-Punkte."
                } else {
                    "+8 Punkte"
                }
                var shown by remember { mutableStateOf(false) }
                LaunchedEffect(winnerName) { shown = true }
                val winScale by animateFloatAsState(
                    targetValue = if (shown) 1f else 0.92f,
                    animationSpec = expressiveSpring(),
                    label = "winScale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.background.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .scale(winScale)
                            .widthIn(max = 520.dp)
                            .padding(24.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = scheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_win_trophy),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(MaterialTheme.shapes.large),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = "$winnerName gewinnt",
                                style = MaterialTheme.typography.headlineMedium,
                                color = winColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = pointsText,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onGameFinished() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = CircleShape
                            ) {
                                Text("Zurück zum Menü")
                            }
                            TextButton(onClick = { hardReset() }) {
                                Text("Nochmal spielen")
                            }
                        }
                    }
                }
            }

            if (s.winner == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            gameState.isPaused = !gameState.isPaused
                            publish()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = CircleShape
                    ) {
                        if (s.isPaused) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (s.isPaused) "Weiter" else "Pause")
                    }
                    FilledTonalButton(
                        onClick = { hardReset() },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Neu")
                    }
                }
            }
        }

        Surface(color = scheme.surfaceContainer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onExitToMenu() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Menü")
                }
                Text(
                    text = if (mode == GameMode.ONE_PLAYER) {
                        "Tippen oder ziehen bewegt deinen Schläger"
                    } else {
                        "Links Spieler 1  ·  Rechts Spieler 2"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { hardReset() },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = CircleShape
                ) {
                    Text("Neues Spiel")
                }
            }
        }
    }
}

private fun drawGameFieldFromSnap(drawScope: DrawScope, s: GameSnap) {
    val w = drawScope.size.width
    val h = drawScope.size.height

    drawScope.drawRect(Color(0xFF0D0D0D))
    drawScope.drawRoundRect(
        color = Color(0xFF3A3D44),
        topLeft = Offset(16f, 16f),
        size = Size(w - 32f, h - 32f),
        cornerRadius = CornerRadius(28f, 28f),
        style = Stroke(width = 3f)
    )

    val dashLength = 18f
    val gap = 14f
    var y = 28f
    while (y < h - 28f) {
        drawScope.drawLine(
            color = Color(0xFF444444),
            start = Offset(w / 2f, y),
            end = Offset(w / 2f, y + dashLength),
            strokeWidth = 3f
        )
        y += dashLength + gap
    }

    val paddleH = s.paddleH.coerceAtLeast(h * 0.08f)
    val paddleW = s.paddleW.coerceAtLeast(12f)
    val leftX = 42f
    val rightX = w - 42f - paddleW
    val leftCenter = s.leftPaddleY * h
    val rightCenter = s.rightPaddleY * h

    drawPingPongPaddle(drawScope, leftX, leftCenter, paddleW, paddleH, isLeft = true)
    drawPingPongPaddle(drawScope, rightX, rightCenter, paddleW, paddleH, isLeft = false)

    // Scale ball position if snap field size differs slightly from draw size
    val sx = if (s.fieldW > 1f) w / s.fieldW else 1f
    val sy = if (s.fieldH > 1f) h / s.fieldH else 1f
    drawPingPongBall(drawScope, s.ballX * sx, s.ballY * sy, s.ballR)
}

private fun drawGameField(drawScope: DrawScope, state: GameState) {
    val w = drawScope.size.width
    val h = drawScope.size.height

    drawScope.drawRect(Color(0xFF0D0D0D))
    drawScope.drawRoundRect(
        color = Color(0xFF3A3D44),
        topLeft = Offset(16f, 16f),
        size = Size(w - 32f, h - 32f),
        cornerRadius = CornerRadius(28f, 28f),
        style = Stroke(width = 3f)
    )

    // Center dashed line (net)
    val dashLength = 18f
    val gap = 14f
    var y = 28f
    while (y < h - 28f) {
        drawScope.drawLine(
            color = Color(0xFF444444),
            start = Offset(w / 2f, y),
            end = Offset(w / 2f, y + dashLength),
            strokeWidth = 3f
        )
        y += dashLength + gap
    }

    val paddleH = state.getPaddleHeight() * state.difficulty.paddleSizeFactor
    val paddleW = state.getPaddleWidth()
    val leftX = state.getLeftPaddleX()
    val leftCenter = state.leftPaddleY * h
    val rightX = state.getRightPaddleX()
    val rightCenter = state.rightPaddleY * h

    // === Left Paddle (Red rubber side - typical for one side) ===
    drawPingPongPaddle(
        drawScope,
        x = leftX,
        centerY = leftCenter,
        width = paddleW,
        height = paddleH,
        isLeft = true
    )

    // === Right Paddle (Black rubber side) ===
    drawPingPongPaddle(
        drawScope,
        x = rightX,
        centerY = rightCenter,
        width = paddleW,
        height = paddleH,
        isLeft = false
    )

    // === Realistic Ping Pong Ball ===
    drawPingPongBall(drawScope, state.ballX, state.ballY, state.getBallRadius())
}

// Old native canvas overlay functions removed.
// We now use clean Compose Text + Box overlays instead (much more reliable across Compose versions).

@Composable
fun PlayerSelectionDialog(
    mode: GameMode,
    difficulty: Difficulty,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var players by remember { mutableStateOf(RankingManager.loadPlayers(context)) }

    var selectedP1 by remember { mutableStateOf(players.firstOrNull()?.name ?: "Du") }
    var selectedP2 by remember { mutableStateOf(if (mode == GameMode.TWO_PLAYER) players.getOrNull(1)?.name ?: "Gegner" else "KI") }

    val scheme = MaterialTheme.colorScheme
    LuminaDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (mode == GameMode.ONE_PLAYER) "Spieler auswählen" else "Zwei Spieler auswählen")
        },
        text = {
            Column {
                Text(
                    text = if (mode == GameMode.ONE_PLAYER)
                        "Gegen die KI, Stufe ${difficulty.label}"
                    else
                        "Lokal auf einem Gerät",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))

                Text(
                    "Spieler 1, links",
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.secondary
                )
                players.forEach { player ->
                    PlayerRow(
                        name = player.name,
                        selected = selectedP1 == player.name,
                        onClick = { selectedP1 = player.name }
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Spieler 2 / KI
                Text(
                    if (mode == GameMode.ONE_PLAYER) "Gegner, KI" else "Spieler 2, rechts",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (mode == GameMode.ONE_PLAYER) scheme.tertiary else scheme.secondary
                )

                if (mode == GameMode.ONE_PLAYER) {
                    PlayerRow(name = "KI (${difficulty.label})", selected = true, onClick = {})
                } else {
                    players.forEach { player ->
                        if (player.name != selectedP1) {
                            PlayerRow(
                                name = player.name,
                                selected = selectedP2 == player.name,
                                onClick = { selectedP2 = player.name }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedP1, selectedP2) },
                shape = CircleShape
            ) {
                Text("Spiel starten")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
private fun PlayerRow(name: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Text("✓", color = scheme.primary, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun RankingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var players by remember { mutableStateOf(RankingManager.loadPlayers(context)) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var newName by remember { mutableStateOf("") }

    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LuminaTopBar(title = "Rangliste", onBack = onBack)
            Text(
                "Lokale Punkte: Einfach 5, Mittel 12, Schwer 25, Sehr schwer 40, Extrem 65, Unmöglich 100. Online-Highscores stehen separat im Menü.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )

            players.sortedByDescending { it.points }.forEachIndexed { index, player ->
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = scheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.primary,
                            modifier = Modifier.width(36.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(player.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${player.points} Punkte · ${player.wins} Siege",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            editingIndex = players.indexOf(player)
                            newName = player.name
                        }) {
                            Text("Bearbeiten")
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    val updated = players + Player("Neuer Spieler ${players.size + 1}")
                    players = updated
                    RankingManager.savePlayers(context, updated)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape
            ) {
                Text("Neuen Spieler hinzufügen")
            }
        }
    }

    if (editingIndex != null) {
        LuminaDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("Spielername ändern") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        editingIndex?.let { idx ->
                            if (idx in players.indices) {
                                val updated = players.toMutableList().apply {
                                    this[idx] = this[idx].copy(name = newName.ifBlank { "Spieler" })
                                }
                                players = updated
                                RankingManager.savePlayers(context, updated)
                            }
                        }
                        editingIndex = null
                    },
                    shape = CircleShape
                ) {
                    Text("Speichern")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIndex = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

@Composable
fun OnlineHighscoreScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { LeaderboardRepository.getInstance(context) }
    var selected by remember { mutableStateOf(Difficulty.MEDIUM) }
    var entries by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var myEntry by remember { mutableStateOf<LeaderboardEntry?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var displayName by remember { mutableStateOf(repo.getDisplayName()) }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(displayName) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(selected, refreshTick) {
        loading = true
        error = null
        info = null
        if (!repo.isAvailable) {
            val (list, msg) = repo.fetchTop(selected)
            entries = list
            myEntry = repo.myScore(selected)
            error = msg ?: "Online-Highscores nicht verfügbar (kein Firebase)."
            loading = false
            return@LaunchedEffect
        }
        try {
            // Warm auth before read
            repo.ensurePlayerId()
            val (list, msg) = repo.fetchTop(selected)
            entries = list
            myEntry = repo.myScore(selected)
            info = msg
            if (list.isEmpty() && msg == null) {
                info = "Noch keine Einträge für ${selected.label}. Gewinne ein 1P-Spiel gegen die KI!"
            }
        } catch (e: Exception) {
            error = e.message ?: "Laden fehlgeschlagen"
            entries = emptyList()
        }
        loading = false
    }

    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 960.dp)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        LuminaTopBar(
            title = "Online-Highscores",
            subtitle = "Punkte gegen die KI, auf allen Geräten",
            onBack = onBack,
            actions = {
                FilledTonalButton(
                    onClick = {
                        nameDraft = displayName
                        showNameDialog = true
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(max = 220.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Difficulty.entries.forEach { diff ->
                val sel = diff == selected
                if (sel) {
                    Button(
                        onClick = { selected = diff },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(diff.label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { selected = diff },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(diff.label)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Nur Siege im 1-Spieler-Modus auf dieser Stufe zählen.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = { refreshTick++ },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Aktualisieren")
            }
        }

        info?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.tertiary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        myEntry?.let { me ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = scheme.primaryContainer
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Du",
                        color = scheme.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${me.score} Punkte · ${me.wins} Siege · ${selected.label}",
                        color = scheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        when {
            loading -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = scheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Highscores werden geladen",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            error != null && entries.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            error ?: "",
                            color = scheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { refreshTick++ }) {
                            Text("Erneut laden")
                        }
                    }
                }
            }
            entries.isEmpty() -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Noch keine Einträge für ${selected.label}.\n" +
                            "Gewinne ein 1-Spieler-Spiel gegen die KI\n" +
                            "auf genau dieser Stufe.",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.uid + it.score }) { entry ->
                        val isMe = myEntry?.uid == entry.uid ||
                            (myEntry != null &&
                                entry.displayName.equals(myEntry!!.displayName, ignoreCase = true) &&
                                entry.score == myEntry!!.score)
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isMe) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${entry.rank}",
                                    color = if (isMe) scheme.onPrimaryContainer else scheme.primary,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.width(40.dp)
                                )
                                Text(
                                    entry.displayName + if (isMe) " · du" else "",
                                    color = if (isMe) scheme.onPrimaryContainer else scheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "${entry.score}",
                                    color = if (isMe) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showNameDialog) {
        val scope = rememberCoroutineScope()
        var saving by remember { mutableStateOf(false) }
        LuminaDialog(
            onDismissRequest = { if (!saving) showNameDialog = false },
            title = { Text("Anzeigename") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it.take(24) },
                        label = { Text("Name im Highscore") },
                        singleLine = true,
                        enabled = !saving,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Wird in der Liste und online aktualisiert.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving && nameDraft.trim().isNotEmpty(),
                    onClick = {
                        saving = true
                        scope.launch {
                            val err = repo.updateDisplayNameEverywhere(nameDraft)
                            displayName = repo.getDisplayName()
                            // Liste + „Du“-Karte sofort anpassen
                            myEntry = myEntry?.copy(displayName = displayName)
                            entries = entries.map { e ->
                                if (myEntry != null &&
                                    (e.uid == myEntry!!.uid || e.uid == "local")
                                ) {
                                    e.copy(displayName = displayName)
                                } else {
                                    e
                                }
                            }
                            saving = false
                            showNameDialog = false
                            refreshTick++ // voll neu laden von Server
                            if (err != null) {
                                Toast.makeText(
                                    context,
                                    "Name lokal gesetzt. Online: $err",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Name gespeichert: $displayName",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                ) {
                    Text(if (saving) "Speichern…" else "Speichern")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = { showNameDialog = false }
                ) {
                    Text("Abbrechen")
                }
            }
        )
    }
}

// === Realistic Ping Pong Ball ===
private fun drawPingPongBall(drawScope: DrawScope, x: Float, y: Float, radius: Float) {
    // Soft shadow
    drawScope.drawCircle(
        color = Color(0x44000000),
        radius = radius * 0.92f,
        center = Offset(x + 2.5f, y + 3.5f)
    )

    // Main ball (slightly off-white)
    drawScope.drawCircle(
        color = Color(0xFFF5F5F5),
        radius = radius,
        center = Offset(x, y)
    )

    // Thin dark edge
    drawScope.drawCircle(
        color = Color(0x33000000),
        radius = radius,
        center = Offset(x, y),
        style = Stroke(width = 1.8f)
    )

    // Classic seam line
    drawScope.drawArc(
        color = Color(0xFFCCCCCC),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(x - radius * 0.65f, y - radius * 0.32f),
        size = Size(radius * 1.3f, radius * 0.64f),
        style = Stroke(width = 1.1f)
    )

    // Plastic highlight
    drawScope.drawCircle(
        color = Color(0xAAFFFFFF),
        radius = radius * 0.28f,
        center = Offset(x - radius * 0.28f, y - radius * 0.30f)
    )
}

// === Realistic Ping Pong Paddle ===
private fun drawPingPongPaddle(
    drawScope: DrawScope,
    x: Float,
    centerY: Float,
    width: Float,
    height: Float,
    isLeft: Boolean
) {
    val bladeColor = if (isLeft) Color(0xFFB71C1C) else Color(0xFF1C1C1C) // Red vs Black
    val handleColor = Color(0xFF2C211B)

    val bladeTop = centerY - height / 2f

    val bladeRadius = CornerRadius(width / 2f, width / 2f)
    drawScope.drawRoundRect(
        color = bladeColor,
        topLeft = Offset(x, bladeTop),
        size = Size(width, height),
        cornerRadius = bladeRadius
    )
    drawScope.drawRoundRect(
        color = Color(0x66000000),
        topLeft = Offset(x, bladeTop),
        size = Size(width, height),
        cornerRadius = bladeRadius,
        style = Stroke(width = 2f)
    )

    // Texture lines on rubber
    val lineSpacing = height / 6.5f
    for (i in 1..5) {
        val ly = bladeTop + i * lineSpacing
        drawScope.drawLine(
            color = Color(0x28FFFFFF),
            start = Offset(x + 2f, ly),
            end = Offset(x + width - 2f, ly),
            strokeWidth = 0.7f
        )
    }

    // Handle
    val handleW = width * 0.52f
    val handleH = height * 0.42f
    val handleX = x + (width - handleW) / 2f
    val handleY = centerY + height / 2f - 1f

    drawScope.drawRoundRect(
        color = handleColor,
        topLeft = Offset(handleX, handleY),
        size = Size(handleW, handleH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f)
    )
}
