import AVFoundation
import UIKit

/// iOS counterpart of Android `HapticAndSound`: paddle beep + light impact, quieter wall tick, score tone + stronger impact.
/// Uses AVAudioPlayer so a missing audio route on Simulator/TestFlight never aborts the match.
final class HapticAndSound {
    private var lastWallToneMs: TimeInterval = 0
    private let impactLight = UIImpactFeedbackGenerator(style: .light)
    private let impactMedium = UIImpactFeedbackGenerator(style: .medium)
    private var players: [AVAudioPlayer] = []
    private var sessionReady = false
    private let audioQueue = DispatchQueue(label: "lumina.pingpong.audio")

    init() {
        impactLight.prepare()
        impactMedium.prepare()
        audioQueue.async { [weak self] in
            self?.prepareSession()
        }
    }

    func hitPaddle() {
        playTone(frequency: 880, duration: 0.035, volume: 0.55)
        DispatchQueue.main.async { [weak self] in
            self?.impactLight.impactOccurred()
            self?.impactLight.prepare()
        }
    }

    func wallBounce() {
        let now = Date().timeIntervalSince1970 * 1000
        if now - lastWallToneMs < 60 { return }
        lastWallToneMs = now
        playTone(frequency: 420, duration: 0.022, volume: 0.28)
    }

    func scorePoint() {
        playTone(frequency: 620, duration: 0.12, volume: 0.7)
        DispatchQueue.main.async { [weak self] in
            self?.impactMedium.impactOccurred()
            self?.impactMedium.prepare()
        }
    }

    func release() {
        audioQueue.async { [weak self] in
            self?.players.forEach { $0.stop() }
            self?.players.removeAll()
        }
    }

    private func prepareSession() {
        do {
            try AVAudioSession.sharedInstance().setCategory(.ambient, mode: .default, options: [.mixWithOthers])
            try AVAudioSession.sharedInstance().setActive(true)
            sessionReady = true
        } catch {
            sessionReady = false
        }
    }

    private func playTone(frequency: Double, duration: Double, volume: Float) {
        audioQueue.async { [weak self] in
            guard let self, self.sessionReady else { return }
            let data = Self.wavTone(frequency: frequency, duration: duration, volume: volume)
            do {
                let player = try AVAudioPlayer(data: data)
                player.volume = 1
                player.prepareToPlay()
                player.play()
                self.players.append(player)
                self.players.removeAll { !$0.isPlaying && $0 !== player }
                if self.players.count > 8 {
                    self.players.removeFirst(self.players.count - 8)
                }
            } catch {
                // Keep gameplay running if a tone cannot be created.
            }
        }
    }

    private static func wavTone(frequency: Double, duration: Double, volume: Float) -> Data {
        let sampleRate = 22_050
        let frameCount = max(1, Int(duration * Double(sampleRate)))
        var samples = [Int16](repeating: 0, count: frameCount)
        let twoPi = 2.0 * Double.pi
        for i in 0..<frameCount {
            let t = Double(i) / Double(sampleRate)
            let envelope = Float(1.0 - (Double(i) / Double(frameCount)))
            let value = Float(sin(twoPi * frequency * t)) * volume * envelope
            samples[i] = Int16(max(-1, min(1, value)) * Float(Int16.max))
        }

        let dataSize = frameCount * 2
        var data = Data()
        func appendASCII(_ s: String) { data.append(contentsOf: s.utf8) }
        func appendUInt16(_ v: UInt16) {
            var le = v.littleEndian
            data.append(Data(bytes: &le, count: 2))
        }
        func appendUInt32(_ v: UInt32) {
            var le = v.littleEndian
            data.append(Data(bytes: &le, count: 4))
        }

        appendASCII("RIFF")
        appendUInt32(UInt32(36 + dataSize))
        appendASCII("WAVE")
        appendASCII("fmt ")
        appendUInt32(16)
        appendUInt16(1)
        appendUInt16(1)
        appendUInt32(UInt32(sampleRate))
        appendUInt32(UInt32(sampleRate * 2))
        appendUInt16(2)
        appendUInt16(16)
        appendASCII("data")
        appendUInt32(UInt32(dataSize))
        samples.withUnsafeBytes { data.append(contentsOf: $0) }
        return data
    }
}
