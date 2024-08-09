import 'package:backoffice/repository/contract_models.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';

@immutable
class SegmentModel extends Equatable {

  const SegmentModel({
    required this.id,
    required this.name,
    required this.description,
    required this.groupingKeys,
    required this.constraintFields,
    required this.constraintRules,
  });

  final String id;
  final String name;
  final String description;
  final List<ContractFieldModel> groupingKeys;
  final List<SegmentConstraintModel> constraintFields;
  final List<SegmentConstraintRuleModel> constraintRules;

  factory SegmentModel.fromJson(Map<String, dynamic> input) {
    final groupingKeys = (input["groupingKeys"] as List<dynamic>)
      .map((fieldJson) => ContractFieldModel.fromJson(fieldJson))
      .toList();
    
    final constraintFields = (input["constraintFields"] as List<dynamic>)
      .map((fieldJson) => SegmentConstraintModel.fromJson(fieldJson))
      .toList();

    final constraintRules = (input["constraintRules"] as List<dynamic>)
        .map((fieldJson) => SegmentConstraintRuleModel.fromJson(fieldJson))
        .toList();
    
    return SegmentModel(
      id: input["segmentId"] as String,
      name: input["name"] as String,
      description: input["description"] as String,
      groupingKeys: groupingKeys,
      constraintFields: constraintFields,
      constraintRules: constraintRules,
    );
  }

  @override
  List<Object?> get props => [id, name, description, groupingKeys, constraintFields, constraintRules];
}

@immutable
class SegmentConstraintModel extends Equatable {

  const SegmentConstraintModel({
    required this.id,
    required this.contractId,
    required this.contractField,
    required this.operator,
    required this.value,
  });

  final String id;
  final String contractId;
  final ContractFieldModel contractField;
  final SegmentConstraintOperator operator;
  final String value;

  factory SegmentConstraintModel.fromJson(Map<String, dynamic> input) {

    final contractField = ContractFieldModel.fromJson(input["contractField"] as Map<String, dynamic>);
    
    return SegmentConstraintModel(
      id: input["id"] as String,
      contractId: input["contractId"] as String,
      contractField: contractField,
      operator: SegmentConstraintOperator.values.byName(input["operator"] as String),
      value: input["value"] as String,
    );
  }

  @override
  List<Object?> get props => [id, contractId, contractField, operator, value];
}

@immutable
class SegmentConstraintRuleModel extends Equatable {

  SegmentConstraintRuleModel({
    this.constraintId = "",
    this.nestedRules = const [],
    required this.operation,
  }) {
    assert(constraintId.isNotEmpty || nestedRules.isNotEmpty);
  }

  final String constraintId;
  final List<SegmentConstraintRuleModel> nestedRules;
  final SegmentConstraintRuleOperation operation;

  factory SegmentConstraintRuleModel.fromJson(Map<String, dynamic> input) {

    final nestedRules = (input["nestedRules"] as List<dynamic>? ?? [])
      .map((fieldJson) => SegmentConstraintRuleModel.fromJson(fieldJson as Map<String, dynamic>))
      .toList();

    return SegmentConstraintRuleModel(
      constraintId: input["constraintId"] as String? ?? "",
      nestedRules: nestedRules,
      operation: SegmentConstraintRuleOperation.values.byName(input["operation"] as String),
    );
  }

  @override
  List<Object?> get props => [constraintId, nestedRules, operation];
}

enum SegmentConstraintOperator {
  EQUAL,
  NOT_EQUAL,
  GREATER_THAN,
  LESS_THAN,
  GREATER_THAN_OR_EQUAL,
  LESS_THAN_OR_EQUAL,

  SUM_GREATER_THAN,
  SUM_GREATER_THAN_OR_EQUAL,
  SUM_LESS_THAN,
  SUM_LESS_THAN_OR_EQUAL,
}

enum SegmentConstraintRuleOperation {
  AND,
  OR,
}
