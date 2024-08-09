import 'package:backoffice/auth/auth0_auth_provider.dart';
import 'package:backoffice/auth/auth_provider.dart';
import 'package:backoffice/auth/fake_auth_provider.dart';
import 'package:backoffice/components/authed_scaffold/authed_scaffold.dart';
import 'package:backoffice/components/nav_bar/nav_bar.dart';
import 'package:backoffice/pages/contracts/contract_view/bloc.dart';
import 'package:backoffice/pages/contracts/contract_view/page.dart';
import 'package:backoffice/pages/contracts/contracts_list/bloc.dart';
import 'package:backoffice/pages/contracts/contracts_list/contracts_list.dart';
import 'package:backoffice/pages/home/home.dart';
import 'package:backoffice/pages/segments/list/bloc.dart';
import 'package:backoffice/pages/segments/list/page.dart';
import 'package:backoffice/pages/virtual_contracts/list/bloc.dart';
import 'package:backoffice/pages/virtual_contracts/list/page.dart';
import 'package:backoffice/pages/virtual_contracts/view/bloc.dart';
import 'package:backoffice/pages/virtual_contracts/view/page.dart';
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:backoffice/repository/segments_repository.dart';
import 'package:flutter/material.dart';
import 'package:flutter_web_plugins/url_strategy.dart';
import 'package:go_router/go_router.dart';
import 'package:fetch_client/fetch_client.dart';


void main() {
  if (!useFakeAuth && (auth0Domain.isEmpty || auth0ClientId.isEmpty)) {
    throw Exception();
  }
  WidgetsFlutterBinding.ensureInitialized();
  usePathUrlStrategy();
  runApp(const MyApp());
}

const apiBaseUrl = String.fromEnvironment("API_BASE_URL");
const useFakeAuth = bool.fromEnvironment("USE_FAKE_AUTH");
const auth0Domain = String.fromEnvironment("AUTH0_DOMAIN");
const auth0ClientId = String.fromEnvironment("AUTH0_CLIENT_ID");
const auth0RedirectUrl = String.fromEnvironment("AUTH0_REDIRECT_URL");

final httpClient = FetchClient(mode: RequestMode.cors);

AuthProvider getAuthProvider() {
  AuthProvider provider;
  if (useFakeAuth) {
    provider = FakeAuthProvider();
  } else {
    provider = Auth0AuthProvider(
        domain: auth0Domain,
        clientId: auth0ClientId,
        redirectUrl: auth0RedirectUrl,
        onAuthProviderLoaded: (provider, credentials) {
          if (credentials == null) {
            provider.login();
          }
        }
    )..init();
  }
  return provider;
}

final authProvider = getAuthProvider();

final contractsRepository = ContractsRepositoryImpl(
  httpClient: httpClient,
  baseUrl: apiBaseUrl,
  authProvider: authProvider,
);

final segmentsRepository = SegmentsRepositoryImpl(
  httpClient: httpClient,
  baseUrl: apiBaseUrl,
  authProvider: authProvider,
);


final contractsBloc = ContractsBloc(contractsRepository);
final virtualContractsBloc = VirtualContractsBloc(contractsRepository);
final segmentsBloc = SegmentsListBloc(segmentsRepository);

final router = GoRouter(
  routes: [
    ShellRoute(
      builder: (BuildContext context, GoRouterState state, Widget child) {
        final navBar = NavBar.goRouter(context, state.matchedLocation);
        return AuthedScaffold(
          authProvider: authProvider,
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
              ],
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
                    final virtualContractId = state.pathParameters['id'] as String;
                    final bloc = VirtualContractViewBloc(virtualContractId: virtualContractId, repository: contractsRepository);
                    return VirtualContractViewPage(
                      bloc: bloc,
                    );
                  }
                ),
              ],
            ),
            GoRoute(
              path: "segments",
              builder: (context, state) => SegmentsListPage(
                bloc: segmentsBloc,
                segmentIdSelected: (segmentId) {
                  context.go("/segments/$segmentId");
                },
              ),
            ),
          ],
        ),
      ],
    ),
  ],
);

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<StatefulWidget> createState() => _State();
}

class _State extends State<MyApp> {

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      title: 'Kortexium',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF00796B)),
        useMaterial3: true,
      ),
      routerConfig: router,
    );
  }
}
