import Foundation

enum RankingStore {
    private static let prefsName = "pingpong_ranking"
    private static let keyPlayers = "players"

    static func loadPlayers(defaults: UserDefaults = .standard) -> [Player] {
        guard let saved = defaults.string(forKey: "\(prefsName).\(keyPlayers)"), !saved.isEmpty else {
            return defaultPlayers()
        }
        return saved.split(separator: ";;").compactMap { entry in
            let parts = entry.split(separator: "|", omittingEmptySubsequences: false).map(String.init)
            guard parts.count >= 3 else { return nil }
            return Player(
                name: parts[0],
                wins: Int(parts[1]) ?? 0,
                points: Int(parts[2]) ?? 0
            )
        }
    }

    static func savePlayers(_ players: [Player], defaults: UserDefaults = .standard) {
        let serialized = players.map { "\($0.name)|\($0.wins)|\($0.points)" }.joined(separator: ";;")
        defaults.set(serialized, forKey: "\(prefsName).\(keyPlayers)")
    }

    static func defaultPlayers() -> [Player] {
        [
            Player(name: "Du"),
            Player(name: "Gegner"),
            Player(name: "Alex"),
            Player(name: "Sam")
        ]
    }

    static func awardPoints(
        playerName: String,
        difficulty: Difficulty? = nil,
        isTwoPlayer: Bool = false,
        defaults: UserDefaults = .standard
    ) {
        var current = loadPlayers(defaults: defaults)
        if let index = current.firstIndex(where: { $0.name == playerName }) {
            current[index] = current[index].withWin(difficulty: difficulty, isTwoPlayerWin: isTwoPlayer)
        } else {
            current.append(Player(name: playerName).withWin(difficulty: difficulty, isTwoPlayerWin: isTwoPlayer))
        }
        savePlayers(current, defaults: defaults)
    }
}

enum HighscoreStore {
    private static let prefix = "pingpong_online"

    static func displayName(defaults: UserDefaults = .standard) -> String {
        let name = defaults.string(forKey: "\(prefix).display_name")?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return name.isEmpty ? "Spieler" : name
    }

    static func setDisplayName(_ name: String, defaults: UserDefaults = .standard) {
        let trimmed = String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(24))
        let value = trimmed.isEmpty ? "Spieler" : trimmed
        defaults.set(value, forKey: "\(prefix).display_name")
        for diff in Difficulty.allCases {
            if defaults.object(forKey: localKey(diff, "score")) != nil {
                defaults.set(value, forKey: localKey(diff, "name"))
            }
        }
    }

    static func localEntry(for difficulty: Difficulty, defaults: UserDefaults = .standard) -> LeaderboardEntry? {
        guard defaults.object(forKey: localKey(difficulty, "score")) != nil else { return nil }
        let score = Int64(defaults.integer(forKey: localKey(difficulty, "score")))
        if score < 0 { return nil }
        let wins = Int64(defaults.integer(forKey: localKey(difficulty, "wins")))
        let name = defaults.string(forKey: localKey(difficulty, "name")) ?? displayName(defaults: defaults)
        return LeaderboardEntry(uid: "local", displayName: name, score: score, wins: wins, rank: 1)
    }

    @discardableResult
    static func submitWin(difficulty: Difficulty, pointsGained: Int, displayName name: String, defaults: UserDefaults = .standard) -> Int64 {
        let resolved = String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(24))
        setDisplayName(resolved.isEmpty ? displayName(defaults: defaults) : resolved, defaults: defaults)
        let previous = localEntry(for: difficulty, defaults: defaults)
        let score = (previous?.score ?? 0) + Int64(pointsGained)
        let wins = (previous?.wins ?? 0) + 1
        defaults.set(Int(score), forKey: localKey(difficulty, "score"))
        defaults.set(Int(wins), forKey: localKey(difficulty, "wins"))
        defaults.set(displayName(defaults: defaults), forKey: localKey(difficulty, "name"))
        return score
    }

    private static func localKey(_ difficulty: Difficulty, _ field: String) -> String {
        "\(prefix).local_\(difficulty.rawValue)_\(field)"
    }
}

enum AppPrefs {
    static let tutorialSeenKey = "pingpong_app_ui.tutorial_seen"

    static func tutorialSeen(defaults: UserDefaults = .standard) -> Bool {
        defaults.bool(forKey: tutorialSeenKey)
    }

    static func setTutorialSeen(_ seen: Bool, defaults: UserDefaults = .standard) {
        defaults.set(seen, forKey: tutorialSeenKey)
    }
}
