import 'package:flutter/foundation.dart';

@immutable
class ContractModel {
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
}

@immutable
class ContractFieldModel {

  const ContractFieldModel({
    required this.name,
    required this.type,
  });

  final String name;
  final String type;

  factory ContractFieldModel.fromJson(Map<String, dynamic> input) {
    return ContractFieldModel(
      name: input["name"] as String,
      type: input["type"] as String,
    );
  }
}
