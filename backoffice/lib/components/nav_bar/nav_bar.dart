import 'package:flutter/material.dart';

class NavBar extends StatelessWidget {
  const NavBar({
    super.key,
    required this.matchedRoute,
    required this.newRouteSelected,
  });

  final String matchedRoute;
  final ValueChanged<String> newRouteSelected;

  @override
  Widget build(BuildContext context) {
    return NavigationRail(destinations: const [
        NavigationRailDestination(icon: Icon(Icons.home_rounded), label: Text("Home")),
        NavigationRailDestination(icon: Icon(Icons.input_rounded), label: Text("Contracts")),
      ],
      selectedIndex: _calculateSelectedIndex(),
      labelType: NavigationRailLabelType.all,
      onDestinationSelected: (index) {
        String newRoute;
        switch (index) {
          case 0:
            newRoute = "/";
          case 1:
            newRoute = "/contracts";
          default:
            throw Exception("index[$index] is not a valid option");
        }
        newRouteSelected(newRoute);
      },
      // extended: true,
    );
  }

  int _calculateSelectedIndex() {
    if (matchedRoute.startsWith("/contracts")) {
      return 1;
    } else {
      return 0;
    }
  }

}