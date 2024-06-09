import 'package:flutter/material.dart';

class GlobalPage extends StatelessWidget {

  GlobalPage({
    super.key,
    required this.navBar,
    required this.pageBody,
  });

  final Widget navBar;
  final Widget pageBody;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Row(
        children: [
          navBar,
          Expanded(
            child: pageBody,
          ),
        ],
      ),
    );
  }
}