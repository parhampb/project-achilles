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
        NavigationRailDestination(icon: Icon(Icons.headphones), label: Text("CFS")),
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
          case 2:
            newRoute = "/computed-contract-fields";
          default:
            throw Exception("index[$index] is not a valid option");
        }
        newRouteSelected(newRoute);
      },
      // extended: true,
    );
  }

  int _calculateSelectedIndex() {
    if (matchedRoute.startsWith("/computed-contract-fields")) {
      return 2;
    } else if (matchedRoute.startsWith("/contracts")) {
      return 1;
    } else {
      return 0;
    }
  }

}