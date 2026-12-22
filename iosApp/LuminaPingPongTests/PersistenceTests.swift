import XCTest
@testable import LuminaPingPong

final class PersistenceTests: XCTestCase {
    private var defaults: UserDefaults!
    private var suiteName: String!

    override func setUp() {
        super.setUp()
        suiteName = "lumina.tests.\(UUID().uuidString)"
        defaults = UserDefaults(suiteName: suiteName)
        defaults.removePersistentDomain(forName: suiteName)
    }

    override func tearDown() {
        defaults.removePersistentDomain(forName: suiteName)
        defaults = nil
        super.tearDown()
    }

    func testRankingRoundTripAndAward() {
        XCTAssertEqual(RankingStore.loadPlayers(defaults: defaults).map(\.name), ["Du", "Gegner", "Alex", "Sam"])
        RankingStore.awardPoints(playerName: "Du", difficulty: .hard, defaults: defaults)
        let players = RankingStore.loadPlayers(defaults: defaults)
        let me = players.first { $0.name == "Du" }
        XCTAssertEqual(me?.wins, 1)
        XCTAssertEqual(me?.points, 25)
    }

    func testTwoPlayerAwardIsEightPoints() {
        RankingStore.awardPoints(playerName: "Alex", isTwoPlayer: true, defaults: defaults)
        XCTAssertEqual(RankingStore.loadPlayers(defaults: defaults).first { $0.name == "Alex" }?.points, 8)
    }

    func testHighscoreAccumulatesPerDifficulty() {
        let first = HighscoreStore.submitWin(difficulty: .easy, pointsGained: 5, displayName: "Du", defaults: defaults)
        let second = HighscoreStore.submitWin(difficulty: .easy, pointsGained: 5, displayName: "Du", defaults: defaults)
        XCTAssertEqual(first, 5)
        XCTAssertEqual(second, 10)
        XCTAssertEqual(HighscoreStore.localEntry(for: .easy, defaults: defaults)?.wins, 2)
        XCTAssertNil(HighscoreStore.localEntry(for: .hard, defaults: defaults))
    }

    func testAchievementsUnlockLocallyWithoutGameCenter() {
        AchievementStore.recordMatch(humanWon1p: true, isTwoPlayer: false, difficulty: .easy, defaults: defaults)
        XCTAssertTrue(AchievementStore.progress(for: .firstWin, defaults: defaults).isComplete)
        XCTAssertTrue(AchievementStore.progress(for: .winEasy, defaults: defaults).isComplete)
        XCTAssertEqual(AchievementStore.progress(for: .wins10, defaults: defaults).steps, 1)
        XCTAssertFalse(AchievementStore.progress(for: .wins10, defaults: defaults).isComplete)

        for _ in 0..<9 {
            AchievementStore.recordMatch(humanWon1p: true, isTwoPlayer: false, difficulty: .medium, defaults: defaults)
        }
        XCTAssertTrue(AchievementStore.progress(for: .wins10, defaults: defaults).isComplete)
        XCTAssertEqual(AchievementStore.progress(for: .wins50, defaults: defaults).steps, 10)
    }

    func testTwoPlayerAchievement() {
        AchievementStore.recordMatch(humanWon1p: false, isTwoPlayer: true, difficulty: nil, defaults: defaults)
        XCTAssertTrue(AchievementStore.progress(for: .twoPlayer, defaults: defaults).isComplete)
        XCTAssertFalse(AchievementStore.progress(for: .firstWin, defaults: defaults).isComplete)
    }

    func testAchievementIDsMatchSetupDoc() {
        XCTAssertEqual(AchievementID.allCases.count, 10)
        XCTAssertEqual(LeaderboardID.allCases.count, 7)
        XCTAssertEqual(AchievementID.wins50.points, 50)
        XCTAssertEqual(LeaderboardID.forDifficulty(.impossible).rawValue, "lumina.pingpong.impossible")
    }
}
