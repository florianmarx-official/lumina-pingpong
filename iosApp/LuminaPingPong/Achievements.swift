import Foundation

enum AchievementID: String, CaseIterable, Identifiable {
    case firstWin = "lumina.pingpong.first_win"
    case winEasy = "lumina.pingpong.win_easy"
    case winMedium = "lumina.pingpong.win_medium"
    case winHard = "lumina.pingpong.win_hard"
    case winVeryHard = "lumina.pingpong.win_very_hard"
    case winExtreme = "lumina.pingpong.win_extreme"
    case winImpossible = "lumina.pingpong.win_impossible"
    case twoPlayer = "lumina.pingpong.two_player"
    case wins10 = "lumina.pingpong.wins_10"
    case wins50 = "lumina.pingpong.wins_50"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .firstWin: return "Erster Sieg"
        case .winEasy: return "Einfach gemeistert"
        case .winMedium: return "Mittel gemeistert"
        case .winHard: return "Schwer gemeistert"
        case .winVeryHard: return "Sehr schwer gemeistert"
        case .winExtreme: return "Extrem gemeistert"
        case .winImpossible: return "Unmöglich!"
        case .twoPlayer: return "Doppelspieler"
        case .wins10: return "10 Siege"
        case .wins50: return "50 Siege"
        }
    }

    var detail: String {
        switch self {
        case .firstWin: return "Gewinne dein erstes Spiel gegen die KI"
        case .winEasy: return "Siege auf Einfach"
        case .winMedium: return "Siege auf Mittel"
        case .winHard: return "Siege auf Schwer"
        case .winVeryHard: return "Siege auf Sehr schwer"
        case .winExtreme: return "Siege auf Extrem"
        case .winImpossible: return "Siege auf Unmöglich"
        case .twoPlayer: return "Gewinne ein lokales 2-Spieler-Match"
        case .wins10: return "Gewinne 10 KI-Matches"
        case .wins50: return "Gewinne 50 KI-Matches"
        }
    }

    var points: Int {
        switch self {
        case .firstWin, .winEasy: return 5
        case .winMedium, .twoPlayer: return 10
        case .winHard: return 15
        case .winVeryHard, .wins10: return 20
        case .winExtreme: return 25
        case .winImpossible, .wins50: return 50
        }
    }

    var targetSteps: Int {
        switch self {
        case .wins10: return 10
        case .wins50: return 50
        default: return 1
        }
    }

    var isIncremental: Bool { targetSteps > 1 }

    var iconName: String {
        switch self {
        case .firstWin: return "AchFirstWin"
        case .winEasy: return "AchEasy"
        case .winMedium: return "AchMedium"
        case .winHard: return "AchHard"
        case .winVeryHard: return "AchVeryHard"
        case .winExtreme: return "AchExtreme"
        case .winImpossible: return "AchImpossible"
        case .twoPlayer: return "AchTwoPlayer"
        case .wins10: return "AchWins10"
        case .wins50: return "AchWins50"
        }
    }

    static func difficultyWin(_ difficulty: Difficulty) -> AchievementID {
        switch difficulty {
        case .easy: return .winEasy
        case .medium: return .winMedium
        case .hard: return .winHard
        case .veryHard: return .winVeryHard
        case .extreme: return .winExtreme
        case .impossible: return .winImpossible
        }
    }
}

enum LeaderboardID: String, CaseIterable, Identifiable {
    case overall = "lumina.pingpong.overall"
    case easy = "lumina.pingpong.easy"
    case medium = "lumina.pingpong.medium"
    case hard = "lumina.pingpong.hard"
    case veryHard = "lumina.pingpong.very_hard"
    case extreme = "lumina.pingpong.extreme"
    case impossible = "lumina.pingpong.impossible"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .overall: return "PingPong – Gesamtpunkte"
        case .easy: return "PingPong – Einfach"
        case .medium: return "PingPong – Mittel"
        case .hard: return "PingPong – Schwer"
        case .veryHard: return "PingPong – Sehr schwer"
        case .extreme: return "PingPong – Extrem"
        case .impossible: return "PingPong – Unmöglich"
        }
    }

    static func forDifficulty(_ difficulty: Difficulty) -> LeaderboardID {
        switch difficulty {
        case .easy: return .easy
        case .medium: return .medium
        case .hard: return .hard
        case .veryHard: return .veryHard
        case .extreme: return .extreme
        case .impossible: return .impossible
        }
    }
}

struct AchievementProgress: Equatable, Identifiable {
    var id: AchievementID
    var steps: Int

    var percent: Double {
        min(100, (Double(steps) / Double(id.targetSteps)) * 100)
    }

    var isComplete: Bool { steps >= id.targetSteps }
}

/// Local achievement + leaderboard mirror. Always works offline.
enum AchievementStore {
    private static let prefix = "pingpong_gamecenter"

    static func progress(for id: AchievementID, defaults: UserDefaults = .standard) -> AchievementProgress {
        let steps = defaults.integer(forKey: key(id, "steps"))
        return AchievementProgress(id: id, steps: max(0, steps))
    }

    static func allProgress(defaults: UserDefaults = .standard) -> [AchievementProgress] {
        AchievementID.allCases.map { progress(for: $0, defaults: defaults) }
    }

    static func setSteps(_ steps: Int, for id: AchievementID, defaults: UserDefaults = .standard) {
        let clamped = min(max(steps, 0), id.targetSteps)
        let current = progress(for: id, defaults: defaults).steps
        defaults.set(max(current, clamped), forKey: key(id, "steps"))
    }

    static func unlock(_ id: AchievementID, defaults: UserDefaults = .standard) {
        setSteps(id.targetSteps, for: id, defaults: defaults)
    }

    static func increment(_ id: AchievementID, by amount: Int = 1, defaults: UserDefaults = .standard) {
        let current = progress(for: id, defaults: defaults).steps
        setSteps(current + amount, for: id, defaults: defaults)
    }

    static func recordMatch(
        humanWon1p: Bool,
        isTwoPlayer: Bool,
        difficulty: Difficulty?,
        defaults: UserDefaults = .standard
    ) {
        if humanWon1p, let difficulty {
            unlock(.firstWin, defaults: defaults)
            unlock(AchievementID.difficultyWin(difficulty), defaults: defaults)
            increment(.wins10, defaults: defaults)
            increment(.wins50, defaults: defaults)
        }
        if isTwoPlayer {
            unlock(.twoPlayer, defaults: defaults)
        }
    }

    static func mergeRemote(percentComplete: Double, identifier: String, defaults: UserDefaults = .standard) {
        guard let id = AchievementID(rawValue: identifier) else { return }
        let remoteSteps = Int((percentComplete / 100.0) * Double(id.targetSteps) + 0.0001)
        setSteps(remoteSteps, for: id, defaults: defaults)
    }

    private static func key(_ id: AchievementID, _ field: String) -> String {
        "\(prefix).\(id.rawValue).\(field)"
    }
}
