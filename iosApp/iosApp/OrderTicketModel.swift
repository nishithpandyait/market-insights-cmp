import SwiftUI
import Shared

/// Example of a NATIVE SwiftUI screen reusing the shared KMP business logic
/// (TradeValidator via the TradeApi facade) without any Compose UI.
@MainActor
final class OrderTicketModel: ObservableObject {
    @Published private(set) var lastPrice = "—"
    @Published private(set) var errors: [String] = []

    private var priceTask: Task<Void, Never>?

    /// Kotlin Flow → Swift AsyncSequence (SKIE). Structured concurrency on both sides:
    /// cancelling this Task cancels the Kotlin coroutine collecting the feed.
    func startObserving(symbol: String) {
        priceTask?.cancel()
        priceTask = Task { [weak self] in
            for await price in TradeApi.shared.lastPrice(symbol: symbol) {
                self?.lastPrice = price
            }
        }
    }

    /// Call from .onDisappear — avoids leaking a Kotlin collector (and a retain cycle across the bridge).
    func stopObserving() {
        priceTask?.cancel()
        priceTask = nil
    }

    func placeOrder(symbol: String, side: Side, quantity: Int64, limit: String) {
        guard let order = TradeApi.shared.limitOrder(symbol: symbol, side: side, quantity: quantity, limitPrice: limit) else {
            errors = ["Enter a valid limit price (max 4 decimals)"]
            return
        }
        // Kotlin sealed interface → exhaustive Swift switch via SKIE's onEnum(of:)
        switch onEnum(of: TradeApi.shared.validate(order: order, lastTradedPrice: lastPrice)) {
        case .valid:
            errors = []
            // submit(order) → OMS
        case .invalid(let invalid):
            errors = invalid.errors.map { $0.message }
        }
    }
}
