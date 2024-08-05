import 'package:backoffice/models/contract_field_type.dart';
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:backoffice/repository/contract_models.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class ContractViewEvent extends Equatable { }

final class ContractViewPageInitiated extends ContractViewEvent {
  @override
  List<Object?> get props => [];
}
final class ContractViewAddNewField extends ContractViewEvent {

  ContractViewAddNewField({
    required this.fieldName,
    required this.fieldType,
  });

  final String fieldName;
  final ContractFieldType fieldType;

  @override
  List<Object?> get props => [fieldName, fieldType];
}

@immutable
final class ContractViewState extends Equatable {

  const ContractViewState({
    required this.isLoading,
    required this.contractName,
    required this.contractDescription,
    required this.contractFields,
  });

  final bool isLoading;
  final String contractName;
  final String contractDescription;
  final List<ContractFieldModel> contractFields;

  ContractViewState copyWith({
    bool? isLoading,
    String? contractName,
    String? contractDescription,
    List<ContractFieldModel>? contractFields,
  }) {
    return ContractViewState(
      isLoading: isLoading ?? this.isLoading,
      contractName: contractName ?? this.contractName,
      contractDescription: contractDescription ?? this.contractDescription,
      contractFields: contractFields ?? this.contractFields,
    );
  }

  @override
  List<Object?> get props => [isLoading, contractName, contractDescription, contractFields];
}

final class ContractViewBloc extends Bloc<ContractViewEvent, ContractViewState> {

  final String contractId;
  final ContractsRepository repository;

  ContractViewBloc({
    required this.contractId,
    required this.repository,
  }): super(const ContractViewState(
    isLoading: true,
    contractName: '',
    contractDescription: '',
    contractFields: [],
  )) {
    on<ContractViewPageInitiated>((event, emit) async {
      final contract = await repository.getContract(contractId);

      emit(state.copyWith(
        isLoading: false,
        contractName: contract.name,
        contractDescription: contract.description,
        contractFields: contract.fields,
      ));
    });

    on<ContractViewAddNewField>((event, emit) async {
      final addedField = ContractFieldModel(name: event.fieldName, type: event.fieldType);
      await repository.updateContractFields(contractId,
        addedFields: [addedField],
      );

      final updatedFields = state.contractFields.toList()..add(addedField);

      emit(state.copyWith(
        contractFields: updatedFields,
      ));
    });
  }
}
