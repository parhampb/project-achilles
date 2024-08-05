import 'dart:async';

import 'package:backoffice/auth/auth_provider.dart';
import 'package:flutter/material.dart';

class AuthedScaffold extends StatefulWidget {

  AuthedScaffold({
    super.key,
    required this.authProvider,
    required this.body,
  });

  final AuthProvider authProvider;
  final Widget body;

  @override
  State<StatefulWidget> createState() => _AuthedScaffoldState();
}

class _AuthedScaffoldState extends State<AuthedScaffold> {
  
  bool _isAuthed = false;

  @override
  void initState() {
    super.initState();
    _isAuthed = widget.authProvider.isLoggedIn();
    if (!_isAuthed) {
      Timer.periodic(const Duration(milliseconds: 500), (timer) {
        if (widget.authProvider.isLoggedIn()) {
          timer.cancel();
          setState(() {
            _isAuthed = true;
          });
        }
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: _isAuthed ? widget.body : _unauthedBody(),
    );
  }

  Widget _unauthedBody() {
    return const Text("Loading");
  }

}
