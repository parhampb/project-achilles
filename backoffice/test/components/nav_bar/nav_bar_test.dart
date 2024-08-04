// import 'package:backoffice/components/nav_bar/nav_bar.dart';
// import 'package:flutter/material.dart';
// import 'package:flutter_test/flutter_test.dart';
//
// void main() {
//   locationChangeHandler(newLocation) {
//     print(newLocation);
//   }
//
//   testWidgets("Given nav bar, when displayed, then all links show correct texts", (tester) async {
//     final widget = NavBar(matchedRoute: "/", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     expect(find.text("Home"), findsOneWidget);
//     expect(find.text("Contracts"), findsOneWidget);
//   });
//
//   testWidgets("Given nav bar with a matched route of /, when displayed, then Home is selected", (tester) async {
//     final widget = NavBar(matchedRoute: "/", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     expectLater(find.byWidget(widget), matchesGoldenFile("nav_bar_home_active.png"));
//   });
//
//   testWidgets("Given nav bar with a matched route of /contracts, when displayed, then Contracts is selected", (tester) async {
//     final widget = NavBar(matchedRoute: "/contracts", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     expectLater(find.byWidget(widget), matchesGoldenFile("nav_bar_contracts_active.png"));
//   });
//
//   testWidgets("Given nav bar with a matched route of an invalid route, when displayed, then Home is selected", (tester) async {
//     final widget = NavBar(matchedRoute: "/invalid-route", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     expectLater(find.byWidget(widget), matchesGoldenFile("nav_bar_home_active.png"));
//   });
//
//   testWidgets("Given nav bar with a matched route of an empty string, when displayed, then Home is selected", (tester) async {
//     final widget = NavBar(matchedRoute: "", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     expectLater(find.byWidget(widget), matchesGoldenFile("nav_bar_home_active.png"));
//   });
//
//   testWidgets("Given nav bar with a matched route of Home, when Contracts is clicked, then Contracts is selected", (tester) async {
//     final widget = NavBar(matchedRoute: "", newRouteSelected: locationChangeHandler,);
//     await tester.pumpWidget(MaterialApp(home: widget,));
//
//     await tester.tap(find.byIcon(Icons.input_rounded));
//
//     await tester.pumpAndSettle();
//
//     expectLater(find.byWidget(widget), matchesGoldenFile("nav_bar_contracts_active.png"));
//   });
//
// }