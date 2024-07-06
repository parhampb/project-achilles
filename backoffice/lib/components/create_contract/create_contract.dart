import 'package:equatable/equatable.dart';
import 'package:flutter/material.dart';

import 'create_contract.desktop.dart' as desktop;

@immutable
class CreateContractData extends Equatable {

  const CreateContractData({
    required this.name,
    required this.description,
  });

  final String name;
  final String description;

  @override
  List<Object?> get props => [name, description];
}

class CreateContract extends StatelessWidget {

  const CreateContract({
    super.key,
    required this.onCreatePressed,
  });

  final ValueChanged<CreateContractData> onCreatePressed;

  @override
  Widget build(BuildContext context) {

    return desktop.CreateContract(onCreatePressed: onCreatePressed,);
  }
}
