
import 'package:backoffice/components/standard_page/standard_page.dart';
import 'package:flutter/material.dart';

class ContractsListPage extends StatefulWidget {
  @override
  State<StatefulWidget> createState() {
    return _ContractsListPageState();
  }

}

class _ContractsListPageState extends State<ContractsListPage> {
  @override
  Widget build(BuildContext context) {
    return StandardPage(
      title: "contracts page",
      pageBody: Text("hello contracts page"),
    );
  }

}