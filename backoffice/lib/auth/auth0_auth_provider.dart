import 'package:auth0_flutter/auth0_flutter.dart';
import 'package:auth0_flutter/auth0_flutter_web.dart';
import 'package:backoffice/auth/auth_provider.dart';
import 'package:flutter/foundation.dart';

class Auth0AuthProvider extends AuthProvider {
  final VoidCallback? onLoginCompleted;
  final Function(Auth0AuthProvider, Credentials?)? onAuthProviderLoaded;

  final String redirectUrl;

  late Auth0Web _auth0;

  Credentials? _credentials;

  Auth0AuthProvider({
    required String domain,
    required String clientId,
    required this.redirectUrl,
    this.onLoginCompleted,
    this.onAuthProviderLoaded,
  }) {
    _auth0 = Auth0Web(domain, clientId);
  }

  void init() async {
    _credentials = await _auth0.onLoad();
    if (onAuthProviderLoaded != null) {
      onAuthProviderLoaded!(this, _credentials);
    }
  }

  void login() async {
    _credentials = await _auth0.loginWithPopup();
  }

  @override
  String getAuthToken() {
    return "Bearer ${_credentials!.idToken}";
  }

  @override
  bool isLoggedIn() => _credentials != null;

}
