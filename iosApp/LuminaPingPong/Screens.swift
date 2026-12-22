import SwiftUI

struct MenuScreen: View {
    @Binding var difficulty: Difficulty
    var gameCenter: GameCenterService
    var onStart: (GameMode, Difficulty) -> Void
    var onOpenRanking: () -> Void
    var onOpenHighscores: () -> Void
    var onOpenAchievements: () -> Void
    var onOpenSettings: () -> Void
    var onShowTutorial: () -> Void

    var body: some View {
        ZStack {
            Image("HeroHome")
                .resizable()
                .scaledToFill()
                .ignoresSafeArea()
            LinearGradient(
                colors: [
                    LuminaTheme.background.opacity(0.92),
                    LuminaTheme.background.opacity(0.78),
                    LuminaTheme.background.opacity(0.94)
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            GeometryReader { geo in
                let wide = geo.size.width >= 720
                ScrollView {
                    Group {
                        if wide {
                            HStack(alignment: .top, spacing: 20) {
                                primaryPane.frame(maxWidth: .infinity)
                                secondaryPane.frame(maxWidth: .infinity)
                            }
                        } else {
                            VStack(spacing: 16) {
                                primaryPane
                                secondaryPane
                            }
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 12)
                    .frame(maxWidth: 1040)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .accessibilityIdentifier("menuScreen")
    }

    private var primaryPane: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Lumina PingPong")
                .font(.largeTitle.bold())
                .foregroundStyle(LuminaTheme.primary)
            Text("6 Stufen  ·  Game Center")
                .font(.subheadline)
                .foregroundStyle(LuminaTheme.onSurfaceVariant)

            if gameCenter.isAuthenticated {
                HStack {
                    Image(systemName: "person.crop.circle.fill")
                    Text(gameCenter.playerDisplayName.isEmpty ? "Game Center" : gameCenter.playerDisplayName)
                        .lineLimit(1)
                    Spacer()
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 10)
                .luminaGlass(cornerRadius: 24)
            }

            Button {
                onStart(.onePlayer, difficulty)
            } label: {
                Label("1 Spieler  ·  \(difficulty.label)", systemImage: "play.fill")
            }
            .buttonStyle(LuminaPrimaryButtonStyle())
            .accessibilityIdentifier("startOnePlayer")

            Button("2 Spieler lokal") {
                onStart(.twoPlayer, difficulty)
            }
            .buttonStyle(LuminaTonalButtonStyle(fill: LuminaTheme.tertiaryContainer, foreground: LuminaTheme.onTertiaryContainer))
            .accessibilityIdentifier("startTwoPlayer")

            Text("Tippen oder ziehen bewegt den Schläger. Sieg bei 11 Punkten und 2 Vorsprung.")
                .font(.caption)
                .foregroundStyle(LuminaTheme.onSurfaceVariant)
        }
    }

    private var secondaryPane: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Schwierigkeit")
                .font(.headline)
                .foregroundStyle(LuminaTheme.onSurface)

            ForEach(Array(Difficulty.allCases.chunked(into: 3).enumerated()), id: \.offset) { _, row in
                HStack(spacing: 8) {
                    ForEach(row) { diff in
                        DifficultyCard(diff: diff, selected: diff == difficulty) {
                            difficulty = diff
                        }
                    }
                    if row.count < 3 {
                        ForEach(0..<(3 - row.count), id: \.self) { _ in
                            Color.clear.frame(maxWidth: .infinity)
                        }
                    }
                }
            }

            HStack(spacing: 8) {
                outlineButton("Highscores", id: "highscoresButton", action: onOpenHighscores)
                outlineButton("Spieler", id: "rankingButton", action: onOpenRanking)
            }
            HStack(spacing: 8) {
                outlineButton("Einstellungen", id: "settingsButton", action: onOpenSettings)
                outlineButton("Tutorial", id: "tutorialButton", action: onShowTutorial)
            }

            VStack(alignment: .leading, spacing: 8) {
                Text(gameCenter.isAuthenticated ? "Game Center verbunden" : "Game Center")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(gameCenter.isAuthenticated ? LuminaTheme.primary : LuminaTheme.onSurfaceVariant)
                HStack(spacing: 8) {
                    Button("Erfolge", action: onOpenAchievements)
                        .buttonStyle(LuminaTonalButtonStyle())
                        .accessibilityIdentifier("achievementsButton")
                    Button("Bestenlisten") {
                        if gameCenter.isAuthenticated {
                            gameCenter.presentLeaderboards()
                        } else {
                            onOpenHighscores()
                        }
                    }
                    .buttonStyle(LuminaTonalButtonStyle())
                    .accessibilityIdentifier("leaderboardsButton")
                }
                if gameCenter.isAuthenticated {
                    Button("Game Center") {
                        gameCenter.presentDashboard()
                    }
                    .buttonStyle(LuminaTonalButtonStyle())
                }
            }
            .padding(14)
            .luminaGlass(cornerRadius: 28)
        }
    }

    private func outlineButton(_ title: String, id: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.headline)
            .foregroundStyle(LuminaTheme.onSurface)
            .frame(maxWidth: .infinity, minHeight: 48)
            .overlay(Capsule().stroke(LuminaTheme.outlineVariant, lineWidth: 1))
            .accessibilityIdentifier(id)
    }
}

struct DifficultyCard: View {
    let diff: Difficulty
    let selected: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            VStack(spacing: 6) {
                Image(diff.iconName)
                    .resizable()
                    .scaledToFill()
                    .frame(height: 52)
                    .clipped()
                Text(diff.label)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(selected ? LuminaTheme.onPrimaryContainer : LuminaTheme.onSurface)
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
                Text("+\(diff.winPoints)")
                    .font(.caption2)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
            }
            .padding(.bottom, 8)
            .frame(maxWidth: .infinity, minHeight: 96)
            .background(selected ? LuminaTheme.primaryContainer : LuminaTheme.surfaceContainerHigh.opacity(0.9))
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 20, style: .continuous)
                    .stroke(selected ? LuminaTheme.primary : LuminaTheme.outlineVariant, lineWidth: selected ? 2 : 1)
            )
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("diff_\(diff.rawValue)")
    }
}

struct SettingsScreen: View {
    var onBack: () -> Void
    var onOpenPrivacy: () -> Void
    var onOpenTerms: () -> Void
    var onRateApp: () -> Void
    var onShowTutorial: () -> Void
    var onOpenGameCenter: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                topBar(title: "Einstellungen", onBack: onBack)
                settingsRow("Datenschutzerklärung", "Wie wir Daten handhaben", "lock.fill", onOpenPrivacy)
                settingsRow("Nutzungsbedingungen", "Regeln der App-Nutzung", "list.bullet", onOpenTerms)
                settingsRow("App bewerten", "Im App Store bewerten", "star.fill", onRateApp)
                settingsRow("Tutorial anzeigen", "Steuerung und Regeln", "info.circle.fill", onShowTutorial)
                settingsRow("Game Center", "Erfolge und Bestenlisten", "gamecontroller.fill", onOpenGameCenter)
                Text("Lumina PingPong · \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.4.4")\nKontakt: florianmarx75@gmail.com")
                    .font(.caption)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
                    .padding(.top, 12)
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .frame(maxWidth: 720)
            .frame(maxWidth: .infinity)
        }
        .background(LuminaTheme.background)
        .accessibilityIdentifier("settingsScreen")
    }
}

struct RankingScreen: View {
    var onBack: () -> Void
    @State private var players = RankingStore.loadPlayers()
    @State private var editing: Player?
    @State private var newName = ""

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                topBar(title: "Rangliste", onBack: onBack)
                Text("Lokale Punkte: Einfach 5, Mittel 12, Schwer 25, Sehr schwer 40, Extrem 65, Unmöglich 100. Game-Center-Bestenlisten stehen separat.")
                    .font(.caption)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)

                ForEach(Array(players.sorted { $0.points > $1.points }.enumerated()), id: \.element.id) { index, player in
                    HStack {
                        Text("\(index + 1)")
                            .font(.title2.bold())
                            .foregroundStyle(LuminaTheme.primary)
                            .frame(width: 36)
                        VStack(alignment: .leading) {
                            Text(player.name).font(.headline)
                            Text("\(player.points) Punkte · \(player.wins) Siege")
                                .font(.caption)
                                .foregroundStyle(LuminaTheme.onSurfaceVariant)
                        }
                        Spacer()
                        Button("Bearbeiten") {
                            editing = player
                            newName = player.name
                        }
                    }
                    .padding(16)
                    .luminaGlass(cornerRadius: 24)
                }

                Button("Neuen Spieler hinzufügen") {
                    players.append(Player(name: "Neuer Spieler \(players.count + 1)"))
                    RankingStore.savePlayers(players)
                }
                .buttonStyle(LuminaTonalButtonStyle())
            }
            .padding(20)
            .frame(maxWidth: 840)
            .frame(maxWidth: .infinity)
        }
        .background(LuminaTheme.background)
        .alert("Spielername ändern", isPresented: Binding(get: { editing != nil }, set: { if !$0 { editing = nil } })) {
            TextField("Name", text: $newName)
            Button("Speichern") {
                if let editing, let idx = players.firstIndex(where: { $0.name == editing.name }) {
                    players[idx].name = newName.isEmpty ? "Spieler" : newName
                    RankingStore.savePlayers(players)
                }
                editing = nil
            }
            Button("Abbrechen", role: .cancel) { editing = nil }
        }
        .accessibilityIdentifier("rankingScreen")
    }
}

struct HighscoreScreen: View {
    var onBack: () -> Void
    @State private var selected: Difficulty = .medium
    @State private var displayName = HighscoreStore.displayName()
    @State private var showName = false
    @State private var nameDraft = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            topBar(title: "Highscores", subtitle: "Punkte gegen die KI, lokal und in Game Center", onBack: onBack)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack {
                    ForEach(Difficulty.allCases) { diff in
                        Button(diff.label) { selected = diff }
                            .font(.headline)
                            .foregroundStyle(diff == selected ? LuminaTheme.onPrimary : LuminaTheme.onSurface)
                            .padding(.horizontal, 16)
                            .frame(minHeight: 48)
                            .background(diff == selected ? LuminaTheme.primary : LuminaTheme.surfaceContainerHigh, in: Capsule())
                    }
                }
            }
            Text("Nur Siege im 1-Spieler-Modus auf dieser Stufe zählen.")
                .font(.caption)
                .foregroundStyle(LuminaTheme.onSurfaceVariant)

            if let me = HighscoreStore.localEntry(for: selected) {
                HStack {
                    Text("Du").font(.headline)
                    Text("\(me.score) Punkte · \(me.wins) Siege · \(selected.label)")
                    Spacer()
                }
                .padding(16)
                .background(LuminaTheme.primaryContainer, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
            } else {
                Spacer()
                Text("Noch keine Einträge für \(selected.label).\nGewinne ein 1-Spieler-Spiel gegen die KI\nauf genau dieser Stufe.")
                    .multilineTextAlignment(.center)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
                    .frame(maxWidth: .infinity)
                Spacer()
            }

            Button("Anzeigename: \(displayName)") {
                nameDraft = displayName
                showName = true
            }
            .buttonStyle(LuminaTonalButtonStyle())
        }
        .padding(20)
        .background(LuminaTheme.background)
        .alert("Anzeigename", isPresented: $showName) {
            TextField("Name im Highscore", text: $nameDraft)
            Button("Speichern") {
                HighscoreStore.setDisplayName(nameDraft)
                displayName = HighscoreStore.displayName()
            }
            Button("Abbrechen", role: .cancel) {}
        }
        .accessibilityIdentifier("highscoreScreen")
    }
}

struct AchievementsScreen: View {
    var gameCenter: GameCenterService
    var onBack: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                topBar(title: "Erfolge", subtitle: gameCenter.isAuthenticated ? "Lokal und Game Center" : "Lokal gespeichert", onBack: onBack)
                ForEach(AchievementStore.allProgress()) { item in
                    HStack(spacing: 12) {
                        Image(item.id.iconName)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 52, height: 52)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                            .opacity(item.isComplete ? 1 : 0.55)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(item.id.title).font(.headline)
                            Text(item.id.detail)
                                .font(.caption)
                                .foregroundStyle(LuminaTheme.onSurfaceVariant)
                            if item.id.isIncremental {
                                ProgressView(value: item.percent, total: 100)
                                    .tint(LuminaTheme.primary)
                                Text("\(item.steps)/\(item.id.targetSteps)")
                                    .font(.caption2)
                                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
                            }
                        }
                        Spacer()
                        Text(item.isComplete ? "✓" : "\(item.id.points)")
                            .foregroundStyle(item.isComplete ? LuminaTheme.primary : LuminaTheme.onSurfaceVariant)
                    }
                    .padding(12)
                    .luminaGlass(cornerRadius: 20)
                }
                if gameCenter.isAuthenticated {
                    Button("Game Center Erfolge") {
                        gameCenter.presentAchievements()
                    }
                    .buttonStyle(LuminaTonalButtonStyle())
                }
            }
            .padding(20)
            .frame(maxWidth: 840)
            .frame(maxWidth: .infinity)
        }
        .background(LuminaTheme.background)
        .accessibilityIdentifier("achievementsScreen")
    }
}

struct PlayerSelectionSheet: View {
    let difficulty: Difficulty
    var onConfirm: (String, String) -> Void
    var onDismiss: () -> Void

    @State private var players = RankingStore.loadPlayers()
    @State private var selectedP1 = RankingStore.loadPlayers().first?.name ?? "Du"
    @State private var selectedP2 = RankingStore.loadPlayers().dropFirst().first?.name ?? "Gegner"

    var body: some View {
        NavigationStack {
            List {
                Section("Spieler 1, links") {
                    ForEach(players) { player in
                        Button {
                            selectedP1 = player.name
                        } label: {
                            HStack {
                                Text(player.name)
                                Spacer()
                                if selectedP1 == player.name { Text("✓") }
                            }
                        }
                    }
                }
                Section("Spieler 2, rechts") {
                    ForEach(players.filter { $0.name != selectedP1 }) { player in
                        Button {
                            selectedP2 = player.name
                        } label: {
                            HStack {
                                Text(player.name)
                                Spacer()
                                if selectedP2 == player.name { Text("✓") }
                            }
                        }
                    }
                }
            }
            .navigationTitle("Zwei Spieler auswählen")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen", action: onDismiss)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Spiel starten") { onConfirm(selectedP1, selectedP2) }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

struct TutorialOverlay: View {
    var onDismiss: () -> Void

    var body: some View {
        ZStack {
            Color.black.opacity(0.55).ignoresSafeArea()
            VStack(alignment: .leading, spacing: 8) {
                Text("Willkommen bei Lumina PingPong")
                    .font(.title2.bold())
                    .foregroundStyle(LuminaTheme.primary)
                Text("1 Spieler: Du links, KI rechts. Tippe oder ziehe auf dem Feld.")
                Text("2 Spieler: Links und rechts steuern je einen Schläger.")
                Text("Sieg: zuerst 11 Punkte mit mindestens 2 Punkten Vorsprung.")
                Text("Highscores zählen nur nach einem Sieg gegen die KI, je Stufe.")
                Text("Game Center speichert Erfolge und Bestenlisten, sobald du angemeldet bist. Das ist optional.")
                Text("Unter Einstellungen findest du Datenschutz, AGB und die Bewertung.")
                Button("Verstanden", action: onDismiss)
                    .buttonStyle(LuminaPrimaryButtonStyle(fill: LuminaTheme.primary, foreground: LuminaTheme.onPrimary))
                    .accessibilityIdentifier("tutorialDismiss")
            }
            .padding(24)
            .frame(maxWidth: 520)
            .luminaGlass(cornerRadius: 28)
            .padding(24)
        }
        .accessibilityIdentifier("tutorialOverlay")
    }
}

func topBar(title: String, subtitle: String? = nil, onBack: @escaping () -> Void) -> some View {
    HStack {
        Button(action: onBack) {
            Image(systemName: "chevron.left")
                .font(.headline)
                .padding(10)
                .luminaGlass(cornerRadius: 16, interactive: true)
        }
        .accessibilityIdentifier("backButton")
        VStack(alignment: .leading) {
            Text(title)
                .font(.title2.bold())
                .foregroundStyle(LuminaTheme.primary)
            if let subtitle {
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
            }
        }
        Spacer()
    }
}

func settingsRow(_ title: String, _ subtitle: String, _ icon: String, _ action: @escaping () -> Void) -> some View {
    Button(action: action) {
        HStack(spacing: 12) {
            Image(systemName: icon)
                .foregroundStyle(LuminaTheme.primary)
                .frame(width: 28)
            VStack(alignment: .leading) {
                Text(title).foregroundStyle(LuminaTheme.onSurface)
                Text(subtitle).font(.caption).foregroundStyle(LuminaTheme.onSurfaceVariant)
            }
            Spacer()
        }
        .padding(14)
        .luminaGlass(cornerRadius: 24, interactive: true)
    }
    .buttonStyle(.plain)
}

private extension Array {
    func chunked(into size: Int) -> [[Element]] {
        stride(from: 0, to: count, by: size).map { Array(self[$0..<Swift.min($0 + size, count)]) }
    }
}
