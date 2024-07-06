
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class ContractListEvent { }

final class ContractsListPageInitiated extends ContractListEvent {}
final class ContractCreationRequest extends ContractListEvent {

  ContractCreationRequest({
    required this.contractName,
    required this.contractDescription,
  });

  final String contractName;
  final String contractDescription;
}

@immutable
final class ContractsState {
  const ContractsState({
    required this.contractsListLoading,
    required this.contracts,

    required this.contractCreating,
    required this.contractIdCreated,
  });

  ContractsState copy({
    bool? contractsListLoading,
    List<ContractListing>? contracts,
    bool? contractCreating,
    String? contractIdCreated,
  }) {
    return ContractsState(
      contractsListLoading: contractsListLoading ?? this.contractsListLoading,
      contracts: contracts ?? this.contracts,

      contractCreating: contractCreating ?? this.contractCreating,
      contractIdCreated: contractIdCreated ?? this.contractIdCreated,
    );
  }

  final bool contractsListLoading;
  final List<ContractListing> contracts;

  final bool contractCreating;
  final String contractIdCreated;
}

@immutable
final class ContractListing {
  const ContractListing({
    required this.id,
    required this.name,
    required this.description,
  });

  final String id;
  final String name;
  final String description;

}

class ContractsBloc extends Bloc<ContractListEvent, ContractsState> {

  ContractsBloc(
    ContractsRepository contractsRepository,
  ): super(ContractsState(
    contractsListLoading: true,
    contracts: List.empty(),
    contractCreating: false,
    contractIdCreated: "",
  )) {
    on<ContractsListPageInitiated>((event, emit) async {
      final contractsRes = await contractsRepository.getContracts();

      final contracts = contractsRes.map<ContractListing>((item) {
        return ContractListing(
          id: item.id,
          name: item.name,
          description: item.description,
        );
      }).toList();

      emit(state.copy(
        contractsListLoading: false,
        contracts: contracts,
      ));
    });
    on<ContractCreationRequest>((event, emit) async {
      emit(state.copy(
        contractCreating: true,
      ));
      final contractId = await contractsRepository.createContract(
        name: event.contractName,
        description: event.contractDescription,
      );

      emit(state.copy(
        contractCreating: false,
        contractIdCreated: contractId,
      ));
    });
  }

}
