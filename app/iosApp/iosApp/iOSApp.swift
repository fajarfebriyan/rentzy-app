import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        MainViewControllerKt.startRentzyKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
