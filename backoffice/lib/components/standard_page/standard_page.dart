import 'package:flutter/material.dart';

class StandardPage extends StatelessWidget {

  StandardPage({
    super.key,
    required this.title,
    required this.pageBody,
  });

  final String title;
  final Widget pageBody;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(title),
      ),
      body: pageBody,
    );
  }
}