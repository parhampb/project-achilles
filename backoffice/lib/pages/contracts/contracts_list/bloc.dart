
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class ContractsListEvent { }

final class ContractsListStarted extends ContractsListEvent {}
final class ContractsListLoadNextPage extends ContractsListEvent {}

@immutable
final class ContractsListState {
  const ContractsListState({
    required this.loading,
    required this.currentCursor,
    required this.contracts,
  });

  final bool loading;
  final int currentCursor;
  final List<Contract> contracts;
}

@immutable
final class Contract {
  const Contract({
    required this.id,
    required this.name,
    required this.description,
  });

  final String id;
  final String name;
  final String description;

}

class ContractsListBloc extends Bloc<ContractsListEvent, ContractsListState> {

  ContractsListBloc(
    ContractsRepository contractsRepository,
  ): super(ContractsListState(
    loading: true,
    currentCursor: 0,
    contracts: List.empty(),
  )) {
    on<ContractsListStarted>((event, emit) async {
      print(event);
      final contractsRes = await contractsRepository.getContracts();

      final contracts = contractsRes.map<Contract>((item) {
        return Contract(
          id: item.id,
          name: item.name,
          description: item.description,
        );
      }).toList();

      emit(ContractsListState(loading: false, currentCursor: 0, contracts: contracts));
    });
    on<ContractsListLoadNextPage>((event, emit) async {
      print(event);
    });
  }

}
