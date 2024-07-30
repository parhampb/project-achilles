
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class VirtualContractListEvent extends Equatable { }

final class VirtualContractsListPageInitiated extends VirtualContractListEvent {
  @override
  List<Object?> get props => [];
}
final class VirtualContractCreationRequest extends VirtualContractListEvent {

  VirtualContractCreationRequest({
    required this.contractName,
    required this.contractDescription,
  });

  final String contractName;
  final String contractDescription;

  @override
  List<Object?> get props => [contractName, contractDescription];
}

@immutable
final class VirtualContractsState extends Equatable {
  const VirtualContractsState({
    required this.contractsListLoading,
    required this.contracts,

    required this.contractCreating,
    required this.contractIdCreated,
  });

  VirtualContractsState copy({
    bool? contractsListLoading,
    List<VirtualContractListing>? contracts,
    bool? contractCreating,
    String? contractIdCreated,
  }) {
    return VirtualContractsState(
      contractsListLoading: contractsListLoading ?? this.contractsListLoading,
      contracts: contracts ?? this.contracts,

      contractCreating: contractCreating ?? this.contractCreating,
      contractIdCreated: contractIdCreated ?? this.contractIdCreated,
    );
  }

  final bool contractsListLoading;
  final List<VirtualContractListing> contracts;

  final bool contractCreating;
  final String contractIdCreated;

  @override
  List<Object?> get props => [contractsListLoading, contracts, contractCreating, contractIdCreated];
}

@immutable
final class VirtualContractListing extends Equatable {
  const VirtualContractListing({
    required this.id,
    required this.name,
    required this.description,
  });

  final String id;
  final String name;
  final String description;

  @override
  List<Object?> get props => [id, name, description];
}

class VirtualContractsBloc extends Bloc<VirtualContractListEvent, VirtualContractsState> {

  VirtualContractsBloc(
    ContractsRepository contractsRepository,
  ): super(VirtualContractsState(
    contractsListLoading: true,
    contracts: List.empty(),
    contractCreating: false,
    contractIdCreated: "",
  )) {
    on<VirtualContractsListPageInitiated>((event, emit) async {
      final contractsRes = await contractsRepository.getVirtualContracts();

      final contracts = contractsRes.map<VirtualContractListing>((item) {
        return VirtualContractListing(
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
    on<VirtualContractCreationRequest>((event, emit) async {
      emit(state.copy(
        contractCreating: true,
      ));
      final contractId = await contractsRepository.createVirtualContract(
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
