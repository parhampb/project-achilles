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
