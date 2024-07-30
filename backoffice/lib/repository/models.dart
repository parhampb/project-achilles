import 'package:backoffice/models/contract_field_type.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';

@immutable
class ContractModel extends Equatable {
  const ContractModel({
    required this.id,
    required this.name,
    required this.description,
    required this.fields,
  });

  final String id;
  final String name;
  final String description;
  final List<ContractFieldModel> fields;
  
  factory ContractModel.fromJson(Map<String, dynamic> input) {
    List<ContractFieldModel> fields = [];
    (input["fields"] as List<dynamic>).forEach((fieldJson) {
      fields.add(ContractFieldModel.fromJson(fieldJson));
    });
    return ContractModel(
      id: input["contractId"] as String,
      name: input["name"] as String,
      description: input["description"] as String,
      fields: fields,
    );
  }

  @override
  List<Object?> get props => [id, name, description, fields];
}

@immutable
class ContractFieldModel extends Equatable {

  const ContractFieldModel({
    required this.name,
    required this.type,
  });

  final String name;
  final ContractFieldType type;

  factory ContractFieldModel.fromJson(Map<String, dynamic> input) {
    return ContractFieldModel(
      name: input["name"] as String,
      type: ContractFieldType.values.byName(input["type"] as String),
    );
  }

  Map<String, dynamic> toJson() => {
    "name": name,
    "type": type.name,
  };

  @override
  List<Object?> get props => [name, type];
}

@immutable
class VirtualContractModel extends Equatable {
  const VirtualContractModel({
    required this.id,
    required this.name,
    required this.description,
    required this.mappedFields,
  });

  final String id;
  final String name;
  final String description;
  final List<VirtualContractFieldModel> mappedFields;

  factory VirtualContractModel.fromJson(Map<String, dynamic> input) {
    final mappedFields = (input["mappedFields"] as List<dynamic>).map((fieldJson) => VirtualContractFieldModel.fromJson(fieldJson)).toList();
    return VirtualContractModel(
      id: input["contractComputedFieldsId"] as String,
      name: input["name"] as String,
      description: input["description"] as String,
      mappedFields: mappedFields,
    );
  }

  @override
  List<Object?> get props => [id, name, description, mappedFields];
}

@immutable
class VirtualContractFieldModel extends Equatable {

  const VirtualContractFieldModel({
    required this.contractId,
    required this.field,
    required this.priority,
  });

  final String contractId;
  final ContractFieldModel field;
  final int priority;

  factory VirtualContractFieldModel.fromJson(Map<String, dynamic> input) {
    return VirtualContractFieldModel(
      contractId: input["contractId"],
      field: ContractFieldModel.fromJson(input["field"]),
      priority: input["priority"],
    );
  }

  Map<String, dynamic> toJson() => {
    "contractId": contractId,
    "field": field.toJson(),
    "priority": priority,
  };

  @override
  List<Object?> get props => [contractId, field, priority];
}