import 'package:backoffice/repository/contracts_repository.dart';
import 'package:backoffice/repository/contract_models.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class VirtualContractViewEvent extends Equatable { }

@immutable
final class VirtualContractViewPageInitiated extends VirtualContractViewEvent {
  @override
  List<Object?> get props => [];
}

@immutable
final class VirtualContractViewLoadAvailableContractFields extends VirtualContractViewEvent {
  @override
  List<Object?> get props => [];
}

@immutable
final class VirtualContractViewAddNewField extends VirtualContractViewEvent {

  VirtualContractViewAddNewField({
    required this.contractId,
    required this.field,
    required this.priority,
  });

  final String contractId;
  final ContractFieldModel field;
  final int priority;

  @override
  List<Object?> get props => [contractId, field, priority];
}

@immutable
final class VirtualContractViewState extends Equatable {

  const VirtualContractViewState({
    required this.isLoading,
    required this.virtualContractName,
    required this.virtualContractDescription,
    required this.virtualContractFields,
    required this.availableContracts,
  });

  final bool isLoading;
  final String virtualContractName;
  final String virtualContractDescription;
  final List<VirtualContractFieldModel> virtualContractFields;
  final List<ContractModel> availableContracts;

  VirtualContractViewState copyWith({
    bool? isLoading,
    String? virtualContractName,
    String? virtualContractDescription,
    List<VirtualContractFieldModel>? virtualContractFields,
    List<ContractModel>? availableContracts,
  }) {
    return VirtualContractViewState(
      isLoading: isLoading ?? this.isLoading,
      virtualContractName: virtualContractName ?? this.virtualContractName,
      virtualContractDescription: virtualContractDescription ?? this.virtualContractDescription,
      virtualContractFields: virtualContractFields ?? this.virtualContractFields,
      availableContracts: availableContracts ?? this.availableContracts,
    );
  }

  @override
  List<Object?> get props => [isLoading, virtualContractName, virtualContractDescription, virtualContractFields, availableContracts];
}

final class VirtualContractViewBloc extends Bloc<VirtualContractViewEvent, VirtualContractViewState> {

  final String virtualContractId;
  final ContractsRepository repository;

  VirtualContractViewBloc({
    required this.virtualContractId,
    required this.repository,
  }): super(const VirtualContractViewState(
    isLoading: true,
    virtualContractName: '',
    virtualContractDescription: '',
    virtualContractFields: [],
    availableContracts: [],
  )) {
    on<VirtualContractViewPageInitiated>((event, emit) async {
      final virtualContract = await repository.getVirtualContract(virtualContractId);

      emit(state.copyWith(
        isLoading: false,
        virtualContractName: virtualContract.name,
        virtualContractDescription: virtualContract.description,
        virtualContractFields: virtualContract.mappedFields,
      ));
    });

    on<VirtualContractViewLoadAvailableContractFields>((event, emit) async {
      print("called 1");
      if (state.availableContracts.isNotEmpty) return;
      print("called 2");
      final contracts = await repository.getContracts();
      print("called 3");
      print(contracts);
      emit(state.copyWith(
        availableContracts: contracts,
      ));
    });

    on<VirtualContractViewAddNewField>((event, emit) async {
      final addedField = VirtualContractFieldModel(contractId: event.contractId, field: event.field, priority: event.priority);
      await repository.assignVirtualContractField(virtualContractId, assignedFields: [addedField]);

      final updatedFields = state.virtualContractFields.toList()..add(addedField);

      emit(state.copyWith(
        virtualContractFields: updatedFields,
      ));
    });
  }
}
