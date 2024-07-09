import 'package:backoffice/models/contract_field_type.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/material.dart';

@immutable
class CreateContractFieldData extends Equatable {

  const CreateContractFieldData({
    required this.name,
    required this.type,
  });

  final String name;
  final ContractFieldType type;

  @override
  List<Object?> get props => [name, type];
}

class CreateContractField extends StatefulWidget {

  const CreateContractField({
    super.key,
    required this.onCreatePressed,
  });

  final ValueChanged<CreateContractFieldData> onCreatePressed;

  @override
  State<StatefulWidget> createState() => _CreateContractState();

}

class _CreateContractState extends State<CreateContractField> {

  final _formKey = GlobalKey<FormState>();

  final _singleLineController = TextEditingController();
  ContractFieldType? fieldType;

  @override
  Widget build(BuildContext context) {
    return Form(
      key: _formKey,
      child: Column(
        children: [
          const Text("Add Field",
            style: TextStyle(
              fontSize: 24,
              fontWeight: FontWeight.bold,
            ),
          ),
          const SizedBox(height: 16),
          TextFormField(
            controller: _singleLineController,
            textCapitalization: TextCapitalization.words,
            decoration: const InputDecoration(
              labelText: 'Name',
              border: OutlineInputBorder(),
            ),
            validator: (value) {
              if (value == null || value.isEmpty) {
                return 'Name is required';
              }
              return null;
            },
          ),
          const SizedBox(height: 16),
          DropdownButtonFormField(
            items: const [
              DropdownMenuItem(
                value: ContractFieldType.STRING,
                child: Text("String"),
              ),
              DropdownMenuItem(
                value: ContractFieldType.INTEGER,
                child: Text("Integer"),
              ),
              DropdownMenuItem(
                value: ContractFieldType.DECIMAL,
                child: Text("Decimal"),
              ),
              DropdownMenuItem(
                value: ContractFieldType.BOOLEAN,
                child: Text("Boolean"),
              ),
            ],
            onChanged: (newValue) {
              fieldType = newValue;
            },
            decoration: const InputDecoration(
              labelText: 'Field Type',
              border: OutlineInputBorder(),
            ),
            validator: (value) {
              if (value == null) {
                return 'Field type is required';
              }
              return null;
            },
          ),
          const SizedBox(height: 16,),
          ElevatedButton(
            onPressed: () {
              if (_formKey.currentState!.validate()) {
                final data = CreateContractFieldData(name: _singleLineController.text, type: ContractFieldType.STRING);
                widget.onCreatePressed(data);
              }
            },
            style: ElevatedButton.styleFrom(
              textStyle: const TextStyle(
                fontSize: 16, // Text size
                fontWeight: FontWeight.bold, // Text weight
                color: Colors.white,
              ),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(10), // Rounded corners
              ),
            ),
            child: const Text("Create"),
          ),
        ],
      ),
    );
  }
}
