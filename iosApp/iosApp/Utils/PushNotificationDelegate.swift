//
//  PushNotificationDelegate.swift
//  iosApp
//
//  The iOS side of push notifications: Firebase Messaging (FCM over APNs) and
//  UNUserNotificationCenter, which Kotlin can't call directly.
//

import UIKit
import UserNotifications
import FirebaseMessaging
import Shared

/// The delegate for Firebase Messaging and `UNUserNotificationCenter`. It handles what only Swift
/// can reach and hands every push event to the shared `PushNotificationManager`:
/// - It's the shared `PushDeviceCallbackDataSource` (registered with Koin at launch), so shared
///   code reads the FCM token and the system permission through it.
/// - It passes new FCM tokens and tapped notifications to `PushNotificationManager`, which
///   registers the token and opens the notification's screen.
///
/// `AppDelegate` calls `configure(application:)` at launch, so a tap that launches the app is
/// delivered too.
final class PushNotificationDelegate: NSObject, PushDeviceCallbackDataSource {
    static let shared = PushNotificationDelegate()

    /// Created in `configure(application:)`, after Koin has started: from then on, the shared
    /// manager registers the push token on every sign-in.
    private var manager: PushNotificationManagerHelper?

    private override init() {
        super.init()
    }

    /// Starts the shared push notification manager, sets the Firebase Messaging and notification
    /// center delegates, and registers with APNs. Call once from
    /// `application(_:didFinishLaunchingWithOptions:)`.
    func configure(application: UIApplication) {
        manager = PushNotificationManagerHelper()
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
    /// the app's own pre-prompt. `onAnswered` gets whether notifications were allowed, on the main
    /// thread; pass it to the screen's ViewModel.
    func requestAuthorization(onAnswered: @escaping (Bool) -> Void) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { granted, error in
            if let error {
                Bark.e("Failed to request notification permission.", throwable: error)
            } else {
                Bark.i("User answered the notification permission prompt (granted: \(granted))")
            }
            DispatchQueue.main.async { onAnswered(granted) }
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

extension PushNotificationDelegate: MessagingDelegate {
    /// Called at every launch with the current FCM token, and again whenever it changes.
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let fcmToken else { return }
        Bark.d("FCM token received")
        DispatchQueue.main.async { [weak self] in
            self?.manager?.onPushTokenChanged(token: fcmToken)
        }
    }
}

// MARK: - UNUserNotificationCenterDelegate

extension PushNotificationDelegate: UNUserNotificationCenterDelegate {
    /// A notification arriving while the app is in the foreground still shows as a banner.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }

    /// The member tapped a notification, with the app running or not: the manager opens its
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
            self?.manager?.onNotificationOpened(payload: payload)
            completionHandler()
        }
    }
}
