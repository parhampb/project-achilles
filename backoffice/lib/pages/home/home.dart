import 'package:backoffice/components/standard_page/standard_page.dart';
import 'package:flutter/material.dart';

class HomePage extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return StandardPage(
        title: "home page",
        pageBody: Text("hello home page"),
    );
  }
}