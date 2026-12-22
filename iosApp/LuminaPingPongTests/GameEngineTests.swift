import XCTest
@testable import LuminaPingPong

final class GameEngineTests: XCTestCase {
    func testResetPlacesBallNearCenterAndServes() {
        let engine = GameEngine(rng: SequenceGameRandom(booleans: [true], floats: [0.5, 0.5]))
        engine.resetForNewGame(width: 1200, height: 600, newDifficulty: .medium)
        XCTAssertEqual(engine.ballX, 600, accuracy: 0.01)
        XCTAssertGreaterThan(engine.vx, 0)
        XCTAssertEqual(engine.leftScore, 0)
        XCTAssertNil(engine.winner)
    }

    func testWinRequiresElevenAndTwoPointLead() {
        let engine = GameEngine(rng: SequenceGameRandom(booleans: [true], floats: [0.5]))
        engine.resetForNewGame(width: 800, height: 400, newDifficulty: .easy)
        engine.leftScore = 10
        engine.rightScore = 10
        engine.ballX = 801
        engine.vx = 560
        engine.update(dt: 0.016, mode: .twoPlayer)
        XCTAssertEqual(engine.leftScore, 11)
        XCTAssertNil(engine.winner)

        engine.leftScore = 11
        engine.rightScore = 10
        engine.ballX = 801
        engine.vx = 560
        engine.isPaused = false
        engine.winner = nil
        engine.update(dt: 0.016, mode: .twoPlayer)
        XCTAssertEqual(engine.leftScore, 12)
        XCTAssertEqual(engine.winner, "left")
    }

    func testSafetyCapEndsMatchAtFifteen() {
        let engine = GameEngine(rng: SequenceGameRandom(booleans: [false], floats: [0.5]))
        engine.resetForNewGame(width: 800, height: 400, newDifficulty: .easy)
        engine.leftScore = 14
        engine.rightScore = 14
        engine.ballX = -1
        engine.vx = -560
        engine.update(dt: 0.016, mode: .twoPlayer)
        XCTAssertEqual(engine.rightScore, 15)
        XCTAssertEqual(engine.winner, "right")
    }

    func testPauseStopsPhysics() {
        let engine = GameEngine(rng: SequenceGameRandom(booleans: [true], floats: [0.5, 0.5]))
        engine.resetForNewGame(width: 1000, height: 500, newDifficulty: .medium)
        let x = engine.ballX
        engine.isPaused = true
        engine.update(dt: 0.05, mode: .onePlayer)
        XCTAssertEqual(engine.ballX, x)
    }

    func testDifficultyTableMatchesAndroid() {
        XCTAssertEqual(Difficulty.easy.aiSpeed, 1.4)
        XCTAssertEqual(Difficulty.medium.speedMultiplier, 1.05)
        XCTAssertEqual(Difficulty.hard.paddleSizeFactor, 0.92)
        XCTAssertEqual(Difficulty.impossible.winPoints, 100)
        XCTAssertEqual(Difficulty.allCases.count, 6)
    }

    func testPaddleClamp() {
        let engine = GameEngine()
        engine.applyPaddle(normalizedY: 0.0, isLeft: true)
        XCTAssertEqual(engine.leftPaddleY, 0.06)
        engine.applyPaddle(normalizedY: 1.0, isLeft: false)
        XCTAssertEqual(engine.rightPaddleY, 0.94)
    }
}
