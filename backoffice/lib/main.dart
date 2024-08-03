import 'package:backoffice/auth/auth0_auth_provider.dart';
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
  if (!useFakeAuth && (auth0Domain.isEmpty || auth0ClientId.isEmpty)) {
    throw Exception();
  }

  usePathUrlStrategy();
  runApp(const MyApp());
}

const apiBaseUrl = String.fromEnvironment("API_BASE_URL");
const useFakeAuth = bool.fromEnvironment("USE_FAKE_AUTH");
const auth0Domain = String.fromEnvironment("AUTH0_DOMAIN");
const auth0ClientId = String.fromEnvironment("AUTH0_CLIENT_ID");
const auth0RedirectUrl = String.fromEnvironment("AUTH0_REDIRECT_URL");

GoRouter createRouter({
  required ContractsRepository contractsRepository,
}) {
  final contractsBloc = ContractsBloc(contractsRepository);
  final virtualContractsBloc = VirtualContractsBloc(contractsRepository);

  return GoRouter(
    initialLocation: "/backoffice",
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
              path: "/backoffice",
              builder: (context, state) => HomePage(),
              routes: [
                GoRoute(
                    path: "contracts",
                    builder: (context, state) => ContractsListPage(
                      contractsBloc: contractsBloc,
                      contractIdSelected: (contractId) {
                        context.go("/backoffice/contracts/$contractId");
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
                        context.go("/backoffice/computed-contract-fields/$virtualContractId");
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
}

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<StatefulWidget> createState() => _State();
}

class _State extends State<MyApp> {

  late GoRouter _router;

  bool _isAuthedIn = false;

  @override
  void initState() {
    super.initState();

    final httpClient = FetchClient(mode: RequestMode.cors);
    final authProvider = Auth0AuthProvider(
      domain: auth0Domain,
      clientId: auth0ClientId,
      redirectUrl: auth0RedirectUrl,
      onAuthProviderLoaded: (provider, credentials) {
        if (credentials == null) {
          provider.login();
        } else {
          setState(() {
            _isAuthedIn = true;
          });
        }
      }
    );

    final contractsRepository = ContractsRepositoryImpl(
      httpClient: httpClient,
      baseUrl: apiBaseUrl,
      authProvider: authProvider,
    );

    _router = createRouter(
      contractsRepository: contractsRepository,
    );

    authProvider.init();
  }

  @override
  Widget build(BuildContext context) {
    return _isAuthedIn ? MaterialApp.router(
      title: 'Kortexium',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF00796B)),
        useMaterial3: true,
      ),
      routerConfig: _router,
    ) : MaterialApp(
      title: "Kortexium",
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF00796B)),
        useMaterial3: true,
      ),
      home: const Text("Loading"),
    );
  }
}
