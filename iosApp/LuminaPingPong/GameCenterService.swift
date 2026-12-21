import GameKit
import SwiftUI
import UIKit

/// Game Center bridge. Local achievement tracking stays authoritative offline.
/// Missing App Store Connect IDs, signed-out players and report failures never surface as alerts.
@MainActor
final class GameCenterService: NSObject, ObservableObject {
    static let shared = GameCenterService()

    @Published private(set) var isAuthenticated = false
    @Published private(set) var playerDisplayName: String = ""
    @Published var authViewController: UIViewController?

    private var didStartAuth = false

    func start() {
        guard !didStartAuth else { return }
        didStartAuth = true
        GKAccessPoint.shared.location = .topLeading
        GKAccessPoint.shared.isActive = false

        GKLocalPlayer.local.authenticateHandler = { [weak self] viewController, error in
            Task { @MainActor in
                guard let self else { return }
                // Signed-out players and missing App Store Connect setup stay silent.
                if error != nil, viewController == nil {
                    self.authViewController = nil
                    self.refreshAuthState()
                    return
                }
                if let viewController {
                    self.authViewController = viewController
                }
                self.refreshAuthState()
                if self.isAuthenticated {
                    self.authViewController = nil
                    await self.syncFromGameCenter()
                    await self.reportLocalProgress()
                }
            }
        }
    }

    func refreshAuthState() {
        isAuthenticated = GKLocalPlayer.local.isAuthenticated
        playerDisplayName = isAuthenticated ? GKLocalPlayer.local.displayName : ""
        if isAuthenticated, !playerDisplayName.isEmpty {
            HighscoreStore.setDisplayName(playerDisplayName)
        }
    }

    func presentDashboard(state: GKGameCenterViewControllerState = .default) {
        guard GKLocalPlayer.local.isAuthenticated else {
            start()
            return
        }
        let controller = GKGameCenterViewController(state: state)
        controller.gameCenterDelegate = self
        present(controller)
    }

    func presentAchievements() {
        presentDashboard(state: .achievements)
    }

    func presentLeaderboards() {
        presentDashboard(state: .leaderboards)
    }

    func onMatchFinished(
        difficulty: Difficulty?,
        humanWon1p: Bool,
        isTwoPlayer: Bool,
        totalScoreForDifficulty: Int64?
    ) {
        AchievementStore.recordMatch(
            humanWon1p: humanWon1p,
            isTwoPlayer: isTwoPlayer,
            difficulty: difficulty
        )

        Task { @MainActor in
            await reportLocalProgress()
            if humanWon1p, let difficulty {
                let score = totalScoreForDifficulty
                    ?? Int64(HighscoreStore.localEntry(for: difficulty)?.score ?? 0)
                await submitScore(score, leaderboard: .forDifficulty(difficulty))
                await submitScore(score, leaderboard: .overall)
            }
        }
    }

    func syncFromGameCenter() async {
        guard GKLocalPlayer.local.isAuthenticated else { return }
        do {
            let remote = try await GKAchievement.loadAchievements()
            for item in remote {
                AchievementStore.mergeRemote(percentComplete: item.percentComplete, identifier: item.identifier)
            }
        } catch {
            // Game Center not configured yet — keep local progress.
        }
    }

    func reportLocalProgress() async {
        guard GKLocalPlayer.local.isAuthenticated else { return }
        var payload: [GKAchievement] = []
        for item in AchievementStore.allProgress() where item.steps > 0 {
            let achievement = GKAchievement(identifier: item.id.rawValue)
            achievement.percentComplete = item.percent
            achievement.showsCompletionBanner = true
            payload.append(achievement)
        }
        guard !payload.isEmpty else { return }
        do {
            try await GKAchievement.report(payload)
        } catch {
            // IDs may not exist in App Store Connect yet.
        }
    }

    func submitScore(_ score: Int64, leaderboard: LeaderboardID) async {
        guard GKLocalPlayer.local.isAuthenticated, score >= 0 else { return }
        do {
            try await GKLeaderboard.submitScore(
                Int(score),
                context: 0,
                player: GKLocalPlayer.local,
                leaderboardIDs: [leaderboard.rawValue]
            )
        } catch {
            // Leaderboard IDs may not exist yet.
        }
    }

    private func present(_ controller: UIViewController) {
        guard let root = Self.topViewController() else { return }
        root.present(controller, animated: true)
    }

    static func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let window = scenes.flatMap(\.windows).first(where: \.isKeyWindow) ?? scenes.first?.windows.first
        var top = window?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}

extension GameCenterService: GKGameCenterControllerDelegate {
    nonisolated func gameCenterViewControllerDidFinish(_ gameCenterViewController: GKGameCenterViewController) {
        Task { @MainActor in
            gameCenterViewController.dismiss(animated: true)
        }
    }
}

struct GameCenterAuthPresenter: UIViewControllerRepresentable {
    @ObservedObject var service: GameCenterService

    func makeUIViewController(context: Context) -> UIViewController {
        UIViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        guard let auth = service.authViewController else { return }
        if uiViewController.presentedViewController == nil {
            uiViewController.present(auth, animated: true)
        }
    }
}
