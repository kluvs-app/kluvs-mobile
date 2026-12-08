//
//  AppDelegate.swift
//  iosApp
//
//  UIKit app delegate, for what SwiftUI's App has no hook for: Firebase setup and APNs.
//

import UIKit
import FirebaseCore
import Shared

final class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        // Before launch finishes, so a notification tap that launched the app is delivered
        PushNotificationDelegate.shared.configure(application: application)
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Bark.d("Registered with APNs")
        PushNotificationDelegate.shared.setAPNsToken(deviceToken)
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        Bark.w("Failed to register with APNs. Push notifications won't arrive on this device.", throwable: error)
    }
}
