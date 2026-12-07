//
//  PushNotificationManager.swift
//  iosApp
//
//  The iOS side of push notifications: Firebase Messaging (FCM over APNs) and
//  UNUserNotificationCenter, which Kotlin can't call directly.
//

import UIKit
import UserNotifications
import FirebaseMessaging
import Shared

/// Owns everything about push notifications that only Swift can reach, and hands it to the shared
/// code:
/// - It's the shared `PushDeviceCallbackDataSource` (registered with Koin at launch), so shared
///   code reads the FCM token and the system permission through it.
/// - It reports new FCM tokens, a newly granted permission and tapped notifications to
///   `AppCoordinator`, which registers the token and opens the notification's screen.
///
/// `AppDelegate` calls `configure(application:)` at launch, so a tap that launches the app is
/// delivered too.
final class PushNotificationManager: NSObject, PushDeviceCallbackDataSource {
    static let shared = PushNotificationManager()

    /// Created on first use, after Koin has started.
    private lazy var appCoordinator = AppCoordinatorHelper()

    private override init() {
        super.init()
    }

    /// Sets the Firebase Messaging and notification center delegates, and registers with APNs.
    /// Call once from `application(_:didFinishLaunchingWithOptions:)`.
    func configure(application: UIApplication) {
        Messaging.messaging().delegate = self
        UNUserNotificationCenter.current().delegate = self
        // Registering for an APNs token needs no permission; showing notifications does
        application.registerForRemoteNotifications()
    }

    /// Hands APNs's device token to Firebase Messaging, which maps it to an FCM token. Needed
    /// because the Firebase app delegate proxy is off (`FirebaseAppDelegateProxyEnabled` = NO).
    func setAPNsToken(_ deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    /// Shows the system notification permission prompt. Call only after the member said "Yes" to
    /// the app's own pre-prompt.
    func requestAuthorization() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { [weak self] granted, error in
            if let error {
                Bark.e("Failed to request notification permission.", throwable: error)
                return
            }
            guard granted else {
                Bark.i("Notification permission declined")
                return
            }
            Bark.i("Notification permission granted")
            DispatchQueue.main.async {
                self?.appCoordinator.onNotificationPermissionGranted()
            }
        }
    }

    // MARK: - PushDeviceCallbackDataSource

    func getToken(onResult: @escaping (String?) -> Void) {
        Messaging.messaging().token { token, error in
            if let error {
                Bark.w("Failed to read the FCM token. Treating it as none.", throwable: error)
                onResult(nil)
                return
            }
            onResult(token)
        }
    }

    func getPermission(onResult: @escaping (NotificationPermission) -> Void) {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            onResult(Self.permission(from: settings.authorizationStatus))
        }
    }

    private static func permission(from status: UNAuthorizationStatus) -> NotificationPermission {
        switch status {
        case .notDetermined: return .notDetermined
        case .denied: return .denied
        case .authorized, .provisional, .ephemeral: return .granted
        @unknown default: return .notDetermined
        }
    }

    /// The notification's data payload as strings: `type`, `club_id`, and `session_id` /
    /// `discussion_id` when present. FCM puts the data keys at the top level of `userInfo`.
    private static func payload(from userInfo: [AnyHashable: Any]) -> [String: String] {
        let keys = ["type", "club_id", "session_id", "discussion_id"]
        var payload: [String: String] = [:]
        for key in keys {
            if let value = userInfo[key] as? String {
                payload[key] = value
            }
        }
        return payload
    }
}

// MARK: - MessagingDelegate

extension PushNotificationManager: MessagingDelegate {
    /// Called at every launch with the current FCM token, and again whenever it changes.
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let fcmToken else { return }
        Bark.d("FCM token received")
        DispatchQueue.main.async { [weak self] in
            self?.appCoordinator.onPushTokenChanged(token: fcmToken)
        }
    }
}

// MARK: - UNUserNotificationCenterDelegate

extension PushNotificationManager: UNUserNotificationCenterDelegate {
    /// A notification arriving while the app is in the foreground still shows as a banner.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }

    /// The member tapped a notification, with the app running or not: `AppCoordinator` opens its
    /// screen once Home shows.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        guard response.actionIdentifier == UNNotificationDefaultActionIdentifier else {
            completionHandler()
            return
        }
        let payload = Self.payload(from: response.notification.request.content.userInfo)
        Bark.i("Notification opened (type: \(payload["type"] ?? "none"))")
        DispatchQueue.main.async { [weak self] in
            self?.appCoordinator.onNotificationOpened(payload: payload)
            completionHandler()
        }
    }
}
