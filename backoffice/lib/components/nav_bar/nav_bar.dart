import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

enum NavBarSelectedItem {
  home,
  contracts,
  virtualContracts,
  segments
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
    } else if (matchedLocation.startsWith("/segments")) {
      matchedNavBarItem = NavBarSelectedItem.segments;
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
          case NavBarSelectedItem.segments:
            GoRouter.of(context).go("/segments");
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
        NavigationRailDestination(icon: Icon(Icons.group), label: Text("Segments")),
      ],
      selectedIndex: NavBarSelectedItem.values.indexOf(matchedNavBarItem),
      labelType: NavigationRailLabelType.all,
      onDestinationSelected: (index) {
        newItemSelected(NavBarSelectedItem.values[index]);
      },
      // extended: true,
    );
  }

}
