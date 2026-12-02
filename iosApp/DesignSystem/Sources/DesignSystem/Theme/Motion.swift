import SwiftUI

// Synced from design-system/tokens.json § motion — do not hardcode durations or easing elsewhere.
extension KluvsTheme {
    public enum motion {
        /// motion.duration.fast — hover, press feedback.
        public static let durationFast: TimeInterval = 0.12
        /// motion.duration.base — standard UI transitions.
        public static let durationBase: TimeInterval = 0.18
        /// motion.duration.screen — screen and page transitions, and Board entries coming and going.
        public static let durationScreen: TimeInterval = 0.26

        /// motion.easing.default — the house identity easing, used for all transitions, over `duration`.
        public static func easingDefault(duration: TimeInterval) -> Animation {
            .timingCurve(0.2, 0.8, 0.2, 1, duration: duration)
        }
    }
}
