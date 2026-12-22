import SwiftUI
import UIKit

@main
struct LuminaPingPongApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate
    @StateObject private var gameCenter = GameCenterService.shared

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(gameCenter)
                .preferredColorScheme(.dark)
                .background(GameCenterAuthPresenter(service: gameCenter))
                .onAppear { gameCenter.start() }
        }
    }
}

final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication, supportedInterfaceOrientationsFor window: UIWindow?) -> UIInterfaceOrientationMask {
        .landscape
    }
}

struct RootView: View {
    @EnvironmentObject private var gameCenter: GameCenterService
    @State private var screen: AppScreen = .menu
    @State private var mode: GameMode = .onePlayer
    @State private var difficulty: Difficulty = .easy
    @State private var player1 = HighscoreStore.displayName().ifBlank("Du")
    @State private var player2 = "Gegner"
    @State private var showTutorial = !AppPrefs.tutorialSeen()
    @State private var showPlayerSheet = false
    @State private var pendingDifficulty: Difficulty = .easy

    var body: some View {
        ZStack {
            LuminaTheme.background.ignoresSafeArea()
            Group {
                switch screen {
                case .menu:
                    MenuScreen(
                        difficulty: $difficulty,
                        gameCenter: gameCenter,
                        onStart: startGame,
                        onOpenRanking: { screen = .ranking },
                        onOpenHighscores: { screen = .highscores },
                        onOpenAchievements: { screen = .achievements },
                        onOpenSettings: { screen = .settings },
                        onShowTutorial: { showTutorial = true }
                    )
                case .game:
                    GameView(
                        mode: mode,
                        difficulty: difficulty,
                        player1: player1,
                        player2: player2,
                        onScoreWin: handleWin,
                        onExitToMenu: { screen = .menu }
                    )
                case .ranking:
                    RankingScreen(onBack: { screen = .menu })
                case .highscores:
                    HighscoreScreen(onBack: { screen = .menu })
                case .achievements:
                    AchievementsScreen(gameCenter: gameCenter, onBack: { screen = .menu })
                case .settings:
                    SettingsScreen(
                        onBack: { screen = .menu },
                        onOpenPrivacy: { openURL("https://lumina-sudoku-80585.web.app/pingpong.html") },
                        onOpenTerms: { openURL("https://lumina-sudoku-80585.web.app/pingpong-terms.html") },
                        onRateApp: { openURL("https://apps.apple.com/search?term=Lumina%20PingPong") },
                        onShowTutorial: {
                            showTutorial = true
                            screen = .menu
                        },
                        onOpenGameCenter: {
                            if gameCenter.isAuthenticated {
                                gameCenter.presentDashboard()
                            } else {
                                screen = .achievements
                            }
                        }
                    )
                }
            }
            .safeAreaPadding(screen == .game ? 0 : 8)

            if showTutorial && screen == .menu {
                TutorialOverlay {
                    showTutorial = false
                    AppPrefs.setTutorialSeen(true)
                }
            }
        }
        .sheet(isPresented: $showPlayerSheet) {
            PlayerSelectionSheet(
                difficulty: pendingDifficulty,
                onConfirm: { p1, p2 in
                    player1 = p1
                    player2 = p2
                    mode = .twoPlayer
                    difficulty = pendingDifficulty
                    showPlayerSheet = false
                    screen = .game
                },
                onDismiss: { showPlayerSheet = false }
            )
        }
        .statusBarHidden(screen == .game)
    }

    private func startGame(_ selectedMode: GameMode, _ selectedDifficulty: Difficulty) {
        mode = selectedMode
        difficulty = selectedDifficulty
        if selectedMode == .onePlayer {
            let name = gameCenter.isAuthenticated && !gameCenter.playerDisplayName.isEmpty
                ? gameCenter.playerDisplayName
                : HighscoreStore.displayName().ifBlank("Du")
            player1 = name
            player2 = "KI"
            HighscoreStore.setDisplayName(name)
            screen = .game
        } else {
            pendingDifficulty = selectedDifficulty
            showPlayerSheet = true
        }
    }

    private func handleWin(
        winnerSide: String,
        diff: Difficulty?,
        humanWon1p: Bool,
        leftScore: Int,
        rightScore: Int,
        rallyCount: Int,
        durationSeconds: Int64
    ) {
        let isLeft = winnerSide == "left"
        let winnerName = isLeft ? player1 : player2
        var total: Int64?

        if mode == .onePlayer, let diff {
            RankingStore.awardPoints(playerName: winnerName, difficulty: diff)
            if humanWon1p {
                total = HighscoreStore.submitWin(difficulty: diff, pointsGained: diff.winPoints, displayName: winnerName)
            }
        } else if mode == .twoPlayer {
            RankingStore.awardPoints(playerName: winnerName, isTwoPlayer: true)
        }

        gameCenter.onMatchFinished(
            difficulty: diff,
            humanWon1p: humanWon1p,
            isTwoPlayer: mode == .twoPlayer,
            totalScoreForDifficulty: total
        )
        _ = leftScore
        _ = rightScore
        _ = rallyCount
        _ = durationSeconds
    }

    private func openURL(_ string: String) {
        guard let url = URL(string: string) else { return }
        UIApplication.shared.open(url)
    }
}

private extension String {
    func ifBlank(_ fallback: String) -> String {
        trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? fallback : self
    }
}
