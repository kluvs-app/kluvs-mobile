import SwiftUI
import Shared
import DesignSystem

@main
struct iOSApp: App {
    // Firebase, APNs and notification taps (see AppDelegate and PushNotificationDelegate)
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    init() {
        SentrySetupKt.initializeSentry()
        startLogging()
        // Swift supplies the push token and notification permission to the shared code
        KoinHelper_iosKt.doInitKoin(pushProviderCallbacks: PushNotificationDelegate.shared)
    }

    var body: some Scene {
        WindowGroup {
            // Incoming URLs (OAuth callbacks and invite Universal Links) are handled inside
            // ContentView, which owns the coordinators they have to be routed through.
            ContentView()
                .tint(KluvsTheme.colors.accent)
        }
    }
    
    private func startLogging() {
        #if DEBUG
        let volume = Level.verbose
        #else
        let volume = Level.debug
        #endif
        
        Bark.autoTagDisabled = false
        Bark.train(trainer: NSLogTrainer(minLevel: Level.verbose))
        Bark.train(trainer: SentryTrainer())
        Bark.v("Bark has been initilized for iOS successfully!")
    }
}
