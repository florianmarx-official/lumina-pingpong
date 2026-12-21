import Foundation

/// Pixel-space physics port of the Android `GameState`.
/// Units match Jetpack Compose Canvas pixels so ball speed, paddle size and AI feel stay identical.
final class GameEngine {
    var width: Float = 0
    var height: Float = 0

    var ballX: Float = 0
    var ballY: Float = 0
    var vx: Float = 0
    var vy: Float = 0

    var leftPaddleY: Float = 0.5
    var rightPaddleY: Float = 0.5

    var leftScore: Int = 0
    var rightScore: Int = 0

    var isPaused: Bool = false
    var winner: String?

    var rallyCount: Int = 0
    var lastHitTime: TimeInterval = 0
    var matchStartedAt: TimeInterval = 0

    var difficulty: Difficulty = .medium

    var onPaddleHit: (() -> Void)?
    var onWallBounce: (() -> Void)?
    var onPointScored: (() -> Void)?

    private let baseSpeed: Float = 560
    private let paddleHeightFactor: Float = 0.20
    private let paddleWidth: Float = 14
    private let ballRadius: Float = 9
    private let winScore: Int = 11

    private var rng: GameRandom
    private let now: () -> TimeInterval

    init(rng: GameRandom = SystemGameRandom(), now: @escaping () -> TimeInterval = { Date().timeIntervalSince1970 }) {
        self.rng = rng
        self.now = now
    }

    func maxBallSpeed() -> Float {
        720 * difficulty.speedMultiplier + 100
    }

    func maxVy() -> Float {
        380 * difficulty.speedMultiplier + 140
    }

    func resetForNewGame(width w: Float, height h: Float, newDifficulty: Difficulty) {
        width = w
        height = h
        difficulty = newDifficulty
        leftScore = 0
        rightScore = 0
        winner = nil
        isPaused = false
        rallyCount = 0
        matchStartedAt = now()
        resetBall(serveToRight: rng.nextBoolean())
    }

    func resetBall(serveToRight: Bool) {
        ballX = width / 2
        ballY = height / 2 + rng.nextFloat() * 60 - 30

        let speed = (baseSpeed + Float(rallyCount) * 14) * difficulty.speedMultiplier
        vx = serveToRight ? speed : -speed
        let maxStartVy = 140 * difficulty.speedMultiplier + 60
        vy = rng.nextFloat() * (maxStartVy * 2) - maxStartVy

        let minVy = 70 * difficulty.speedMultiplier
        if abs(vy) < minVy {
            vy = vy >= 0 ? minVy : -minVy
        }
    }

    func update(dt: Float, mode: GameMode) {
        if width <= 0 || height <= 0 || isPaused || winner != nil { return }

        let paddleH = height * paddleHeightFactor * difficulty.paddleSizeFactor
        let leftPaddleX: Float = 42
        let rightPaddleX = width - 42 - paddleWidth

        if mode == .onePlayer {
            let error: Float = difficulty == .easy ? (rng.nextFloat() - 0.5) * 0.12 : 0
            let targetNorm = min(max(ballY / height + error, 0.08), 0.92)
            let baseAi = difficulty.aiSpeed
            let rallyAi: Float
            if difficulty == .easy {
                rallyAi = min(Float(rallyCount) / 12, 0.8)
            } else {
                rallyAi = min(Float(rallyCount) / 5, 4.0) * difficulty.speedMultiplier
            }
            let aiSpeed = baseAi + rallyAi
            rightPaddleY = rightPaddleY + (targetNorm - rightPaddleY) * aiSpeed * dt
            rightPaddleY = min(max(rightPaddleY, 0.06), 0.94)
        }

        let rallyCap: Float = difficulty == .easy ? 0.18 : 0.45
        let rallyRate: Float = difficulty == .easy ? 0.008 : 0.018
        let moveMul = 1.02 + min(Float(rallyCount) * rallyRate, rallyCap)
        ballX += vx * dt * moveMul
        ballY += vy * dt * moveMul

        if ballY - ballRadius < 0 {
            ballY = ballRadius
            vy = -vy * 0.995
            onWallBounce?()
        } else if ballY + ballRadius > height {
            ballY = height - ballRadius
            vy = -vy * 0.995
            onWallBounce?()
        }

        let hitBoost = 1.055 + (difficulty.speedMultiplier - 1) * 0.025
        let vyKick = 280 + 100 * difficulty.speedMultiplier
        let vyLimit = maxVy()

        let leftPaddleCenter = leftPaddleY * height
        if ballX - ballRadius < leftPaddleX + paddleWidth &&
            ballX + ballRadius > leftPaddleX &&
            ballY > leftPaddleCenter - paddleH / 2 &&
            ballY < leftPaddleCenter + paddleH / 2 {
            ballX = leftPaddleX + paddleWidth + ballRadius + 1
            vx = abs(vx) * hitBoost
            let cap = maxBallSpeed()
            if vx > cap { vx = cap }
            let hitOffset = (ballY - leftPaddleCenter) / (paddleH / 2)
            vy += hitOffset * vyKick
            vy = min(max(vy, -vyLimit), vyLimit)
            rallyCount += 1
            lastHitTime = now()
            onPaddleHit?()
        }

        let rightPaddleCenter = rightPaddleY * height
        if ballX + ballRadius > rightPaddleX &&
            ballX - ballRadius < rightPaddleX + paddleWidth &&
            ballY > rightPaddleCenter - paddleH / 2 &&
            ballY < rightPaddleCenter + paddleH / 2 {
            ballX = rightPaddleX - ballRadius - 1
            vx = -abs(vx) * hitBoost
            let cap = maxBallSpeed()
            if abs(vx) > cap { vx = -cap }
            let hitOffset = (ballY - rightPaddleCenter) / (paddleH / 2)
            vy += hitOffset * vyKick
            vy = min(max(vy, -vyLimit), vyLimit)
            rallyCount += 1
            lastHitTime = now()
            onPaddleHit?()
        }

        if ballX < 0 {
            rightScore += 1
            onPointScored?()
            checkWin()
            if winner == nil { resetBall(serveToRight: true) }
        } else if ballX > width {
            leftScore += 1
            onPointScored?()
            checkWin()
            if winner == nil { resetBall(serveToRight: false) }
        }
    }

    private func checkWin() {
        if winner != nil { return }
        let lead = abs(leftScore - rightScore)
        if (leftScore >= winScore || rightScore >= winScore) && lead >= 2 {
            winner = leftScore > rightScore ? "left" : "right"
        } else if leftScore >= winScore + 4 || rightScore >= winScore + 4 {
            winner = leftScore > rightScore ? "left" : "right"
        }
    }

    func paddleHeight() -> Float { height * paddleHeightFactor }
    func paddleWidthValue() -> Float { paddleWidth }
    func ballRadiusValue() -> Float { ballRadius }
    func leftPaddleX() -> Float { 42 }
    func rightPaddleX() -> Float { width - 42 - paddleWidth }

    func matchDurationSeconds() -> Int64 {
        if matchStartedAt <= 0 { return 0 }
        return Int64(max(0, now() - matchStartedAt))
    }

    func applyPaddle(normalizedY: Float, isLeft: Bool) {
        let clamped = min(max(normalizedY, 0.06), 0.94)
        if isLeft {
            leftPaddleY = clamped
        } else {
            rightPaddleY = clamped
        }
    }
}

struct GameSnapshot: Equatable {
    var seq: Int = 0
    var ready: Bool = false
    var ballX: Float = 0
    var ballY: Float = 0
    var ballR: Float = 9
    var leftPaddleY: Float = 0.5
    var rightPaddleY: Float = 0.5
    var leftScore: Int = 0
    var rightScore: Int = 0
    var fieldW: Float = 0
    var fieldH: Float = 0
    var paddleH: Float = 0
    var paddleW: Float = 14
    var isPaused: Bool = false
    var winner: String?
}
