import SwiftUI
import UIKit

struct GameView: View {
    let mode: GameMode
    let difficulty: Difficulty
    let player1: String
    let player2: String
    var onScoreWin: (String, Difficulty?, Bool, Int, Int, Int, Int64) -> Void
    var onExitToMenu: () -> Void

    @StateObject private var session = GameSession()

    var body: some View {
        GeometryReader { geo in
            let insets = geo.safeAreaInsets
            VStack(spacing: 0) {
                scoreBar
                    .padding(.horizontal, 16)
                    .padding(.top, 4)
                    .padding(.bottom, 4)

                ZStack {
                    GameCanvas(session: session, mode: mode, difficulty: difficulty)
                    if !session.snapshot.ready {
                        VStack(spacing: 12) {
                            ProgressView()
                                .tint(LuminaTheme.primary)
                            Text("Spielfeld wird vorbereitet")
                                .foregroundStyle(LuminaTheme.onSurfaceVariant)
                        }
                    }
                    if session.snapshot.isPaused && session.snapshot.winner == nil {
                        Color.black.opacity(0.62)
                        Text("Pause")
                            .font(.largeTitle.bold())
                            .padding(.horizontal, 36)
                            .padding(.vertical, 20)
                            .luminaGlass(cornerRadius: 28)
                    }
                    if let winner = session.snapshot.winner {
                        winOverlay(winner: winner)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)

                bottomBar
            }
            .padding(.leading, max(insets.leading, 8))
            .padding(.trailing, max(insets.trailing, 8))
            .padding(.bottom, max(insets.bottom, 4))
            .background(LuminaTheme.background)
        }
        .background(LuminaTheme.background.ignoresSafeArea())
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        .onAppear {
            session.configure(mode: mode, difficulty: difficulty, onScoreWin: onScoreWin)
            session.start()
        }
        .accessibilityIdentifier("gameScreen")
    }

    private var scoreBar: some View {
        HStack(spacing: 12) {
            Text("\(session.snapshot.leftScore)")
                .font(.system(size: 36, weight: .bold, design: .monospaced))
                .foregroundStyle(LuminaTheme.secondary)
            Spacer()
            VStack(spacing: 2) {
                Text(mode == .onePlayer ? "1 Spieler · KI" : "2 Spieler")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(LuminaTheme.primary)
                Text(difficulty.label)
                    .font(.caption)
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
            }
            Spacer()
            Text("\(session.snapshot.rightScore)")
                .font(.system(size: 36, weight: .bold, design: .monospaced))
                .foregroundStyle(LuminaTheme.tertiary)
            if session.snapshot.winner == nil {
                Button(session.snapshot.isPaused ? "Weiter" : "Pause") {
                    session.togglePause()
                }
                .buttonStyle(LuminaTonalButtonStyle())
                .frame(width: 110)
                .accessibilityIdentifier("pauseButton")

                Button("Neu") {
                    session.hardReset()
                }
                .buttonStyle(LuminaTonalButtonStyle())
                .frame(width: 80)
            }
        }
    }

    private var bottomBar: some View {
        HStack {
            Button("Menü", action: onExitToMenu)
                .foregroundStyle(LuminaTheme.primary)
                .frame(minHeight: 48)
                .accessibilityIdentifier("menuButton")
            Spacer()
            Text(mode == .onePlayer ? "Tippen oder ziehen bewegt deinen Schläger" : "Links Spieler 1  ·  Rechts Spieler 2")
                .font(.caption)
                .foregroundStyle(LuminaTheme.onSurfaceVariant)
                .multilineTextAlignment(.center)
            Spacer()
            Button("Neues Spiel") { session.hardReset() }
                .buttonStyle(LuminaTonalButtonStyle())
                .frame(width: 140)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(LuminaTheme.surfaceContainer)
    }

    @ViewBuilder
    private func winOverlay(winner: String) -> some View {
        let isLeft = winner == "left"
        let winnerName = isLeft ? player1 : player2
        let humanWon1p = mode == .onePlayer && isLeft
        let pointsText: String = {
            if mode == .onePlayer {
                return humanWon1p ? "+\(difficulty.winPoints) Punkte" : "Die KI gewinnt. Keine Punkte."
            }
            return "+8 Punkte"
        }()

        Color.black.opacity(0.82)
        VStack(spacing: 10) {
            Image("WinTrophy")
                .resizable()
                .scaledToFill()
                .frame(width: 112, height: 112)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            Text("\(winnerName) gewinnt")
                .font(.title.bold())
                .foregroundStyle(isLeft ? LuminaTheme.secondary : LuminaTheme.tertiary)
            Text(pointsText)
                .font(.headline)
                .foregroundStyle(LuminaTheme.primary)
            Button("Zurück zum Menü", action: onExitToMenu)
                .buttonStyle(LuminaPrimaryButtonStyle(fill: LuminaTheme.primary, foreground: LuminaTheme.onPrimary))
            Button("Nochmal spielen") { session.hardReset() }
                .foregroundStyle(LuminaTheme.primary)
        }
        .padding(24)
        .frame(maxWidth: 520)
        .luminaGlass(cornerRadius: 28)
        .padding(24)
    }
}

@MainActor
final class GameSession: ObservableObject {
    @Published var snapshot = GameSnapshot()

    let engine = GameEngine()
    private var mode: GameMode = .onePlayer
    private var difficulty: Difficulty = .easy
    private var canvasW: Float = 0
    private var canvasH: Float = 0
    private var scoreSubmitted = false
    private var lastDate: Date?
    private var running = false
    private var timer: Timer?
    private var audio: HapticAndSound?
    private var onScoreWin: ((String, Difficulty?, Bool, Int, Int, Int, Int64) -> Void)?
    func configure(
        mode: GameMode,
        difficulty: Difficulty,
        onScoreWin: @escaping (String, Difficulty?, Bool, Int, Int, Int, Int64) -> Void
    ) {
        self.mode = mode
        self.difficulty = difficulty
        self.onScoreWin = onScoreWin
        if audio == nil {
            audio = HapticAndSound()
        }
        engine.onPaddleHit = { [weak self] in self?.audio?.hitPaddle() }
        engine.onWallBounce = { [weak self] in self?.audio?.wallBounce() }
        engine.onPointScored = { [weak self] in self?.audio?.scorePoint() }
    }

    func start() {
        lastDate = Date()
        running = true
        timer?.invalidate()
        let timer = Timer(timeInterval: 1.0 / 60.0, repeats: true) { [weak self] _ in
            self?.frame(at: Date())
        }
        RunLoop.main.add(timer, forMode: .common)
        self.timer = timer
    }

    deinit {
        timer?.invalidate()
    }

    func frame(at date: Date) {
        guard running else { return }
        if lastDate == nil {
            lastDate = date
        }
        let dt = Float(min(max(date.timeIntervalSince(lastDate ?? date), 0.008), 0.05))
        lastDate = date

        if canvasW >= 32, canvasH >= 32, engine.width < 32 {
            engine.resetForNewGame(width: canvasW, height: canvasH, newDifficulty: difficulty)
        }
        if engine.width >= 32, !engine.isPaused, engine.winner == nil {
            engine.update(dt: dt, mode: mode)
        }
        publish()
        submitWinIfNeeded()
    }

    func ensureReady(pointSize: CGSize, scale: CGFloat) {
        _ = scale
        // Point-space field: Android constants were authored like density-independent units.
        // Using raw pixels made paddles ~5 pt wide on modern iPhones and unplayable.
        let w = Float(pointSize.width)
        let h = Float(pointSize.height)
        guard w >= 32, h >= 32 else { return }
        canvasW = w
        canvasH = h
        if engine.width < 32 || engine.height < 32 {
            engine.resetForNewGame(width: w, height: h, newDifficulty: difficulty)
            scoreSubmitted = false
            publish()
        } else if abs(engine.width - w) > 2 || abs(engine.height - h) > 2 {
            engine.width = w
            engine.height = h
            publish()
        }
    }

    func handleTouches(_ points: [CGPoint], fieldSize: CGSize) {
        let h = max(Float(fieldSize.height), 1)
        let w = max(Float(fieldSize.width), 1)
        for point in points {
            let normY = min(max(Float(point.y) / h, 0.06), 0.94)
            if mode == .onePlayer {
                engine.applyPaddle(normalizedY: normY, isLeft: true)
            } else if Float(point.x) < w * 0.5 {
                engine.applyPaddle(normalizedY: normY, isLeft: true)
            } else {
                engine.applyPaddle(normalizedY: normY, isLeft: false)
            }
        }
        publish()
    }

    func togglePause() {
        engine.isPaused.toggle()
        publish()
    }

    func hardReset() {
        let w = canvasW >= 32 ? canvasW : engine.width
        let h = canvasH >= 32 ? canvasH : engine.height
        guard w >= 32, h >= 32 else { return }
        engine.resetForNewGame(width: w, height: h, newDifficulty: difficulty)
        scoreSubmitted = false
        publish()
    }

    private func submitWinIfNeeded() {
        guard let winner = snapshot.winner, !scoreSubmitted else { return }
        scoreSubmitted = true
        let isLeft = winner == "left"
        // Names are applied by GameView via callback using stored player names in parent.
        onScoreWin?(
            isLeft ? "left" : "right",
            mode == .onePlayer ? difficulty : nil,
            mode == .onePlayer && isLeft,
            snapshot.leftScore,
            snapshot.rightScore,
            engine.rallyCount,
            engine.matchDurationSeconds()
        )
    }

    private func publish() {
        let ready = engine.width >= 32 && engine.height >= 32
        snapshot = GameSnapshot(
            seq: snapshot.seq + 1,
            ready: ready,
            ballX: engine.ballX,
            ballY: engine.ballY,
            ballR: engine.ballRadiusValue(),
            leftPaddleY: engine.leftPaddleY,
            rightPaddleY: engine.rightPaddleY,
            leftScore: engine.leftScore,
            rightScore: engine.rightScore,
            fieldW: engine.width,
            fieldH: engine.height,
            paddleH: ready ? engine.paddleHeight() * engine.difficulty.paddleSizeFactor : 0,
            paddleW: engine.paddleWidthValue(),
            isPaused: engine.isPaused,
            winner: engine.winner
        )
    }

}

struct GameCanvas: View {
    @ObservedObject var session: GameSession
    let mode: GameMode
    let difficulty: Difficulty

    var body: some View {
        GeometryReader { geo in
            ZStack {
                Canvas { context, size in
                    drawField(context: context, size: size, snap: session.snapshot)
                }
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { value in
                            session.handleTouches([value.location], fieldSize: geo.size)
                        }
                )
                MultiTouchPad { points in
                    session.handleTouches(points, fieldSize: geo.size)
                }
                .frame(width: geo.size.width, height: geo.size.height)
                .clipped()
            }
            .onAppear {
                session.ensureReady(pointSize: geo.size, scale: 1)
            }
            .onChange(of: geo.size) { _, newSize in
                session.ensureReady(pointSize: newSize, scale: 1)
            }
        }
        .accessibilityIdentifier("gameCanvas")
    }

    private func drawField(context: GraphicsContext, size: CGSize, snap: GameSnapshot) {
        let w = size.width
        let h = size.height
        context.fill(Path(CGRect(origin: .zero, size: size)), with: .color(Color(red: 0.051, green: 0.051, blue: 0.051)))

        let border = Path(roundedRect: CGRect(x: 16, y: 16, width: w - 32, height: h - 32), cornerRadius: 28)
        context.stroke(border, with: .color(Color(red: 0.227, green: 0.239, blue: 0.267)), lineWidth: 3)

        var y: CGFloat = 28
        let dash: CGFloat = 18
        let gap: CGFloat = 14
        while y < h - 28 {
            var line = Path()
            line.move(to: CGPoint(x: w / 2, y: y))
            line.addLine(to: CGPoint(x: w / 2, y: y + dash))
            context.stroke(line, with: .color(Color(white: 0.267)), lineWidth: 3)
            y += dash + gap
        }

        guard snap.ready else { return }

        let paddleH = CGFloat(max(snap.paddleH, snap.fieldH * 0.08))
        let paddleW = CGFloat(max(snap.paddleW, 12))
        let leftX: CGFloat = 42
        let rightX = w - 42 - paddleW
        drawPaddle(context: context, x: leftX, centerY: CGFloat(snap.leftPaddleY) * h, width: paddleW, height: paddleH, isLeft: true)
        drawPaddle(context: context, x: rightX, centerY: CGFloat(snap.rightPaddleY) * h, width: paddleW, height: paddleH, isLeft: false)

        let sx = snap.fieldW > 1 ? w / CGFloat(snap.fieldW) : 1
        let sy = snap.fieldH > 1 ? h / CGFloat(snap.fieldH) : 1
        drawBall(context: context, x: CGFloat(snap.ballX) * sx, y: CGFloat(snap.ballY) * sy, radius: CGFloat(snap.ballR))
        _ = mode
        _ = difficulty
    }

    private func drawPaddle(context: GraphicsContext, x: CGFloat, centerY: CGFloat, width: CGFloat, height: CGFloat, isLeft: Bool) {
        let blade = isLeft ? Color(red: 0.718, green: 0.110, blue: 0.110) : Color(red: 0.22, green: 0.22, blue: 0.24)
        let top = centerY - height / 2
        let rect = CGRect(x: x, y: top, width: width, height: height)
        let path = Path(roundedRect: rect, cornerRadius: width / 2)
        context.fill(path, with: .color(blade))
        context.stroke(path, with: .color(.white.opacity(0.28)), lineWidth: 1.5)

        let spacing = height / 6.5
        for i in 1...5 {
            var line = Path()
            let ly = top + CGFloat(i) * spacing
            line.move(to: CGPoint(x: x + 2, y: ly))
            line.addLine(to: CGPoint(x: x + width - 2, y: ly))
            context.stroke(line, with: .color(.white.opacity(0.16)), lineWidth: 0.7)
        }

        let handleW = width * 0.52
        let handleH = height * 0.42
        let handleX = x + (width - handleW) / 2
        let handleY = centerY + height / 2 - 1
        let handle = Path(roundedRect: CGRect(x: handleX, y: handleY, width: handleW, height: handleH), cornerRadius: 2.5)
        context.fill(handle, with: .color(Color(red: 0.173, green: 0.129, blue: 0.106)))
    }

    private func drawBall(context: GraphicsContext, x: CGFloat, y: CGFloat, radius: CGFloat) {
        context.fill(Path(ellipseIn: CGRect(x: x - radius * 0.92 + 2.5, y: y - radius * 0.92 + 3.5, width: radius * 1.84, height: radius * 1.84)), with: .color(.black.opacity(0.27)))
        context.fill(Path(ellipseIn: CGRect(x: x - radius, y: y - radius, width: radius * 2, height: radius * 2)), with: .color(Color(white: 0.96)))
        context.stroke(Path(ellipseIn: CGRect(x: x - radius, y: y - radius, width: radius * 2, height: radius * 2)), with: .color(.black.opacity(0.2)), lineWidth: 1.8)
        context.fill(Path(ellipseIn: CGRect(x: x - radius * 0.28 - radius * 0.28, y: y - radius * 0.30 - radius * 0.28, width: radius * 0.56, height: radius * 0.56)), with: .color(.white.opacity(0.67)))
    }
}

struct MultiTouchPad: UIViewRepresentable {
    var onTouches: ([CGPoint]) -> Void

    func makeUIView(context: Context) -> TouchView {
        let view = TouchView()
        view.onTouches = onTouches
        view.isMultipleTouchEnabled = true
        view.backgroundColor = .clear
        view.clipsToBounds = true
        view.isUserInteractionEnabled = true
        return view
    }

    func updateUIView(_ uiView: TouchView, context: Context) {
        uiView.onTouches = onTouches
    }

    final class TouchView: UIView {
        var onTouches: (([CGPoint]) -> Void)?

        override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
            report(event)
        }

        override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent?) {
            report(event)
        }

        private func report(_ event: UIEvent?) {
            let points = (event?.allTouches ?? []).filter { $0.phase != .ended && $0.phase != .cancelled }.map { $0.location(in: self) }
            if !points.isEmpty {
                onTouches?(points)
            }
        }
    }
}
