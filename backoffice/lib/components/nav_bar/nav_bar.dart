import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

enum NavBarSelectedItem {
  home,
  contracts,
  virtualContracts,
}

class NavBar extends StatelessWidget {
  const NavBar({
    super.key,
    required this.matchedNavBarItem,
    required this.newItemSelected,
  });

  factory NavBar.goRouter(BuildContext context, String matchedLocation) {
    NavBarSelectedItem matchedNavBarItem;
    if (matchedLocation.startsWith("/computed-contract-fields")) {
      matchedNavBarItem = NavBarSelectedItem.virtualContracts;
    } else if (matchedLocation.startsWith("/contracts")) {
      matchedNavBarItem = NavBarSelectedItem.contracts;
    } else {
      matchedNavBarItem = NavBarSelectedItem.home;
    }
    return NavBar(
      matchedNavBarItem: matchedNavBarItem,
      newItemSelected: (NavBarSelectedItem newItem) {
        switch (newItem) {
          case NavBarSelectedItem.home:
            GoRouter.of(context).go("/");
            break;
          case NavBarSelectedItem.contracts:
            GoRouter.of(context).go("/contracts");
            break;
          case NavBarSelectedItem.virtualContracts:
            GoRouter.of(context).go("/computed-contract-fields");
            break;
        }
      },
    );
  }

  final NavBarSelectedItem matchedNavBarItem;
  final ValueChanged<NavBarSelectedItem> newItemSelected;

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
        NavBarSelectedItem newItem;
        switch (index) {
          case 0:
            newItem = NavBarSelectedItem.home;
          case 1:
            newItem = NavBarSelectedItem.contracts;
          case 2:
            newItem = NavBarSelectedItem.virtualContracts;
          default:
            throw Exception("index[$index] is not a valid option");
        }
        newItemSelected(newItem);
      },
      // extended: true,
    );
  }

  int _calculateSelectedIndex() {
    switch (matchedNavBarItem) {
      case NavBarSelectedItem.home:
        return 0;
      case NavBarSelectedItem.contracts:
        return 1;
      case NavBarSelectedItem.virtualContracts:
        return 2;
    }
  }

}
