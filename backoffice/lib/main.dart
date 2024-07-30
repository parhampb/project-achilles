import 'package:backoffice/auth/fake_auth_provider.dart';
import 'package:backoffice/components/nav_bar/nav_bar.dart';
import 'package:backoffice/pages/contracts/contract_view/bloc.dart';
import 'package:backoffice/pages/contracts/contract_view/contract_view.dart';
import 'package:backoffice/pages/contracts/contracts_list/bloc.dart';
import 'package:backoffice/pages/contracts/contracts_list/contracts_list.dart';
import 'package:backoffice/pages/home/home.dart';
import 'package:backoffice/pages/virtual_contracts/list/bloc.dart';
import 'package:backoffice/pages/virtual_contracts/list/page.dart';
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

final authProvider = FakeAuthProvider();

const apiBaseUrl = String.fromEnvironment("API_BASE_URL");

final contractsRepository = ContractsRepository(httpClient: httpClient, baseUrl: apiBaseUrl, authProvider: authProvider);
final contractsBloc = ContractsBloc(contractsRepository);
final virtualContractsBloc = VirtualContractsBloc(contractsRepository);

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
                contractsBloc: contractsBloc,
                contractIdSelected: (contractId) {
                  context.go("/contracts/$contractId");
                },
              ),
              routes: [
                GoRoute(
                  path: ":id",
                  builder: (context, state) {
                    final contractId = state.pathParameters['id'] as String;
                    final bloc = ContractViewBloc(contractId: contractId, repository: contractsRepository);
                    return ContractViewPage(
                      bloc: bloc,
                    );
                  }
                ),
              ]
            ),
            GoRoute(
                path: "computed-contract-fields",
                builder: (context, state) => VirtualContractsListPage(
                  bloc: virtualContractsBloc,
                  virtualContractIdSelected: (virtualContractId) {
                    context.go("/computed-contract-fields/$virtualContractId");
                  },
                ),
                routes: [
                  GoRoute(
                      path: ":id",
                      builder: (context, state) {
                        final contractId = state.pathParameters['id'] as String;
                        final bloc = ContractViewBloc(contractId: contractId, repository: contractsRepository);
                        return ContractViewPage(
                          bloc: bloc,
                        );
                      }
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

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'Kortexium',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF00796B)),
        useMaterial3: true,
      ),
      routerConfig: _router,
    );
  }
}
