import 'package:backoffice/auth/auth_provider.dart';

class FakeAuthProvider extends AuthProvider {

  @override
  String getAuthToken() => "Fake Token";

  @override
  bool isLoggedIn() => true;

}
