import 'package:backoffice/components/nav_bar/nav_bar.dart';
import 'package:backoffice/pages/contracts/contracts_list/contracts_list.dart';
import 'package:backoffice/pages/home/home.dart';
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:flutter/material.dart';
import 'package:flutter_web_plugins/url_strategy.dart';
import 'package:go_router/go_router.dart';
import 'package:fetch_client/fetch_client.dart';


void main() {
  usePathUrlStrategy();
  runApp(const MyApp());
}

final httpClient = FetchClient(mode: RequestMode.cors);

final contractsRepository = ContractsRepository(httpClient: httpClient, baseUrl: const String.fromEnvironment("API_BASE_URL"));

final _router = GoRouter(
  routes: [
    ShellRoute(
      builder: (BuildContext context, GoRouterState state, Widget child) {
        routeChangedHandler(newLocation) {
          GoRouter.of(context).go(newLocation);
        }
        final navBar = NavBar(
          matchedRoute: state.matchedLocation,
          newRouteSelected: routeChangedHandler,
        );
        return Scaffold(
          body: Row(
            children: [
              navBar,
              Expanded(
                child: child,
              ),
            ],
          ),
        );
      },
      routes: [
        GoRoute(
          path: "/",
          builder: (context, state) => HomePage(),
          routes: [
            GoRoute(
              path: "contracts",
              builder: (context, state) => ContractsListPage(
                contractsRepository: contractsRepository,
                contractIdSelected: (contractId) {
                  context.go("/contracts/$contractId");
                },
              ),
              routes: [
                GoRoute(
                  path: ":id",
                  builder: (context, state) => HomePage(),
                ),
              ]
            ),
          ]
        ),
      ],
    ),
  ],

);

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  // This widget is the root of your application.
  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'Flutter Demo',
      theme: ThemeData(
        // This is the theme of your application.
        //
        // TRY THIS: Try running your application with "flutter run". You'll see
        // the application has a purple toolbar. Then, without quitting the app,
        // try changing the seedColor in the colorScheme below to Colors.green
        // and then invoke "hot reload" (save your changes or press the "hot
        // reload" button in a Flutter-supported IDE, or press "r" if you used
        // the command line to start the app).
        //
        // Notice that the counter didn't reset back to zero; the application
        // state is not lost during the reload. To reset the state, use hot
        // restart instead.
        //
        // This works for code too, not just values: Most code changes can be
        // tested with just a hot reload.
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.green),
        useMaterial3: true,
      ),
      routerConfig: _router,
    );
  }
}
