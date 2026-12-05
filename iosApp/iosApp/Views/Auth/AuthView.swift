//
//  AuthView.swift
//  iosApp
//
//  Login and Sign up: the same form in either mode, each its own screen on Login's stack
//
import SwiftUI
import Shared

struct AuthView: View {
    @StateObject private var viewModel = AuthViewModelWrapper()
    @StateObject private var oauthHandler = OAuthCallbackHandler.shared
    let mode: AuthMode

    var body: some View {
        Group {
            switch viewModel.authState {
            case .loading:
                LoadingView()
            case .authenticated:
                EmptyView() // Navigation handled by AppCoordinator
            case .unauthenticated, .emailConfirmationPending:
                AuthFormView(
                    mode: mode,
                    viewModel: viewModel,
                    onForgotPassword: viewModel.onForgotPasswordClicked,
                    onSwitchMode: mode == .login ? viewModel.onSignUpClicked : viewModel.onSignInClicked
                )
            }
        }
        // Listens outside the loading switch: a failure arrives right as the form comes back,
        // and an effect sent with no listener is dropped.
        .screenEffects(viewModel.screenEffectSource)
        .onChange(of: oauthHandler.callbackUrl) { _, newUrl in
            if let url = newUrl {
                viewModel.handleOAuthCallback(callbackUrl: url.absoluteString)
                oauthHandler.clearCallback()
            }
        }
        // Sign up goes back through its "Sign in" link or swipe-back, as on Android
        .toolbar(mode == .signup ? .hidden : .automatic, for: .navigationBar)
        .authSignupSentSheet(
            isPresented: isEmailConfirmationPendingBinding,
            email: emailConfirmationPendingEmail,
            onDismiss: { viewModel.dismissEmailConfirmationSheet() }
        )
    }

    private var emailConfirmationPendingEmail: String {
        if case .emailConfirmationPending(let email) = viewModel.authState {
            return email
        }
        return ""
    }

    private var isEmailConfirmationPendingBinding: Binding<Bool> {
        Binding(
            get: {
                if case .emailConfirmationPending = viewModel.authState {
                    return true
                }
                return false
            },
            set: { newValue in
                if !newValue {
                    viewModel.dismissEmailConfirmationSheet()
                }
            }
        )
    }
}

#Preview {
    AuthView(mode: .login)
        .environmentObject(RootSnackbars())
}
