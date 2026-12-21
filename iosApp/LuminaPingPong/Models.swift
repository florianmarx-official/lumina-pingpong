import Foundation

enum GameMode: String, Equatable {
    case onePlayer
    case twoPlayer
}

enum Difficulty: String, CaseIterable, Identifiable {
    case easy = "EASY"
    case medium = "MEDIUM"
    case hard = "HARD"
    case veryHard = "VERY_HARD"
    case extreme = "EXTREME"
    case impossible = "IMPOSSIBLE"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .easy: return "Einfach"
        case .medium: return "Mittel"
        case .hard: return "Schwer"
        case .veryHard: return "Sehr schwer"
        case .extreme: return "Extrem schwer"
        case .impossible: return "Unmöglich"
        }
    }

    var aiSpeed: Float {
        switch self {
        case .easy: return 1.4
        case .medium: return 3.8
        case .hard: return 5.5
        case .veryHard: return 7.0
        case .extreme: return 8.8
        case .impossible: return 11.0
        }
    }

    var speedMultiplier: Float {
        switch self {
        case .easy: return 0.62
        case .medium: return 1.05
        case .hard: return 1.40
        case .veryHard: return 1.80
        case .extreme: return 2.25
        case .impossible: return 2.85
        }
    }

    var paddleSizeFactor: Float {
        switch self {
        case .easy: return 1.45
        case .medium: return 1.10
        case .hard: return 0.92
        case .veryHard: return 0.78
        case .extreme: return 0.66
        case .impossible: return 0.55
        }
    }

    var winPoints: Int {
        switch self {
        case .easy: return 5
        case .medium: return 12
        case .hard: return 25
        case .veryHard: return 40
        case .extreme: return 65
        case .impossible: return 100
        }
    }

    var iconName: String {
        switch self {
        case .easy: return "DiffEasy"
        case .medium: return "DiffMedium"
        case .hard: return "DiffHard"
        case .veryHard: return "DiffVeryHard"
        case .extreme: return "DiffExtreme"
        case .impossible: return "DiffImpossible"
        }
    }
}

struct Player: Equatable, Identifiable {
    var name: String
    var wins: Int = 0
    var points: Int = 0

    var id: String { name }

    func withWin(difficulty: Difficulty? = nil, isTwoPlayerWin: Bool = false) -> Player {
        let gained: Int
        if isTwoPlayerWin {
            gained = 8
        } else if let difficulty {
            gained = difficulty.winPoints
        } else {
            gained = 8
        }
        return Player(name: name, wins: wins + 1, points: points + gained)
    }
}

struct LeaderboardEntry: Equatable, Identifiable {
    var uid: String
    var displayName: String
    var score: Int64
    var wins: Int64
    var rank: Int = 0

    var id: String { uid + "-\(score)" }
}

enum AppScreen: String {
    case menu
    case game
    case ranking
    case highscores
    case achievements
    case settings
}

protocol GameRandom: AnyObject {
    func nextBoolean() -> Bool
    func nextFloat() -> Float
}

final class SystemGameRandom: GameRandom {
    func nextBoolean() -> Bool { Bool.random() }
    func nextFloat() -> Float { Float.random(in: 0..<1) }
}

final class SequenceGameRandom: GameRandom {
    var booleans: [Bool]
    var floats: [Float]
    private var boolIndex = 0
    private var floatIndex = 0

    init(booleans: [Bool] = [true], floats: [Float] = [0.5]) {
        self.booleans = booleans
        self.floats = floats
    }

    func nextBoolean() -> Bool {
        defer { boolIndex += 1 }
        return booleans[boolIndex % max(booleans.count, 1)]
    }

    func nextFloat() -> Float {
        defer { floatIndex += 1 }
        return floats[floatIndex % max(floats.count, 1)]
    }
}
