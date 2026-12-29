import AuthenticationServices
import SwiftUI
import Shared
//
//  AuthFormView.swift
//  iosApp
//
//  Main auth form UI (equivalent to Android's AuthFormContent)
//
import DesignSystem

struct AuthFormView: View {
    let mode: AuthMode
    @ObservedObject var viewModel: AuthViewModelWrapper
    /// Login's "Forgot password?" link.
    let onForgotPassword: () -> Void
    /// The footer link to the other mode: Sign up on Login, Sign in on Sign up.
    let onSwitchMode: () -> Void

    @FocusState private var focusedField: Field?
    @State private var snackbarData: SnackbarData?

    enum Field {
        case email, password, confirmPassword
    }

    /// Friendly copy for an Apple Sign-In failure, keyed off Apple's error code rather than its
    /// system-generated description. `.unknown` is what iOS reports when the device has no
    /// iCloud account signed in, so it gets an actionable hint. The raw error goes to Bark.
    private func appleSignInMessage(for error: Error) -> String {
        guard let authError = error as? ASAuthorizationError else {
            return String(localized: "error_apple_sign_in_failed")
        }
        switch authError.code {
        case .unknown:
            return String(localized: "error_apple_sign_in_icloud")
        default:
            return String(localized: "error_apple_sign_in_failed")
        }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Spacer()
                    .frame(height: 24)

                AuthMasthead(
                    voicePhrase: mode == .login
                        ? String(localized: "welcome_back")
                        : String(localized: "welcome_in"),
                    subhead: mode == .login
                        ? String(localized: "sign_in_subhead")
                        : String(localized: "sign_up_subhead")
                )

                Spacer().frame(height: 8)

                SocialButton(
                    text: String(localized: "continue_with_apple"),
                    icon: IconType.brandApple,
                    backgroundColor: .black,
                    textColor: .white,
                    action: {
                        AppleSignInHandler.shared.signIn { result in
                            switch result {
                            case .success(let idToken):
                                viewModel.signInWithApple(idToken: idToken)
                            case .failure(let error):
                                // Don't show error for user cancellation
                                if let authError = error as? ASAuthorizationError,
                                   authError.code == .canceled {
                                    return
                                }
                                Bark.e("Apple Sign-In failed", throwable: error)
                                snackbarData = SnackbarData(message: appleSignInMessage(for: error), variant: .danger)
                            }
                        }
                    }
                )

                SocialButton(
                    text: String(localized: "continue_with_discord"),
                    icon: IconType.brandDiscord,
                    backgroundColor: .discordBlue,
                    textColor: .white,
                    action: {
                        viewModel.signInWithDiscord()
                    }
                )

                SocialButton(
                    text: String(localized: "continue_with_google"),
                    icon: IconType.brandGoogle,
                    backgroundColor: .googleGray,
                    textColor: .googleTextGray,
                    action: {
                        viewModel.signInWithGoogle()
                    },
                    iconSize: 24
                )

                TextDividerView(text: String(localized: "or_continue_with_email"))

                // Email field
                InputField(
                    label: String(localized: "email"),
                    value: Binding(
                        get: { viewModel.emailField },
                        set: { viewModel.onEmailChanged($0) }
                    ),
                    error: viewModel.emailError,
                    helperText: viewModel.emailError == nil ? String(localized: "hint_email") : nil,
                    keyboardType: .emailAddress,
                    submitLabel: .next,
                    onSubmit: { focusedField = .password }
                )
                .focused($focusedField, equals: .email)

                // Password field
                PasswordField(
                    label: String(localized: "password"),
                    value: Binding(
                        get: { viewModel.passwordField },
                        set: { viewModel.onPasswordChanged($0) }
                    ),
                    error: viewModel.passwordError,
                    helperText: viewModel.passwordError == nil ? (mode == .login ? String(localized: "min_eight_characters") : String(localized: "min_eight_characters")) : nil,
                    submitLabel: mode == .login ? .go : .next,
                    onSubmit: {
                        if mode == .login {
                            viewModel.signIn()
                        } else {
                            focusedField = .confirmPassword
                        }
                    }
                )
                .focused($focusedField, equals: .password)

                // Confirm password (signup only)
                if mode == .signup {
                    PasswordField(
                        label: String(localized: "confirm_password"),
                        value: Binding(
                            get: { viewModel.confirmPasswordField },
                            set: { viewModel.onConfirmPasswordChanged($0) }
                        ),
                        error: viewModel.confirmPasswordError,
                        helperText: viewModel.confirmPasswordError == nil ? String(localized: "match_password_above") : nil,
                        submitLabel: .go,
                        onSubmit: { viewModel.signUp() }
                    )
                    .focused($focusedField, equals: .confirmPassword)
                }

                // Forgot password (login only)
                if mode == .login {
                    HStack {
                        Spacer()
                        TextButton(text: String(localized: "forgot_password"), action: onForgotPassword, emphasized: true)
                    }
                    .frame(height: 20) // Fixed height to match signup spacing
                }

                // Submit button
                PrimaryButton(text: String(localized: mode == .login ? "sign_in" : "sign_up"), action: {
                    if mode == .login {
                        viewModel.signIn()
                    } else {
                        viewModel.signUp()
                    }
                }, fillWidth: true)

                // Navigation link
                // The negative spacing takes back most of the button's side padding, so the line
                // reads as one sentence
                HStack(spacing: -8) {
                    Text(String(localized: mode == .login ? "dont_have_an_account" : "already_have_an_account"))
                        .kluvsStyle(KluvsTheme.typography.body.medium)
                        .foregroundColor(KluvsTheme.colors.contentMuted)

                    TextButton(text: String(localized: mode == .login ? "sign_up" : "sign_in"), action: onSwitchMode, emphasized: true)
                }

                Spacer().frame(height: 12)

                AuthFooter()

                Spacer()
            }
            .padding(16)
        }
        // Without this, `.snackbar`'s bottom-anchored overlay positions itself against the
        // ScrollView's content height (landing next to AuthFooter) instead of the actual screen
        // bottom — a ScrollView only claims as much height as its content needs unless told
        // otherwise.
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        // Only the native Apple Sign-In failure, which never reaches the shared ViewModel.
        // Every other failure is a screen effect, shown by AuthView's `.screenEffects`.
        .snackbar($snackbarData)
    }
}

enum AuthMode {
    case login
    case signup
}

#Preview {
    AuthFormView(
        mode: .login,
        viewModel: AuthViewModelWrapper(),
        onForgotPassword: {},
        onSwitchMode: {}
    )
}
