import 'package:flutter/material.dart';

import 'create_contract.dart';

class CreateContractDesktop extends StatefulWidget {

  const CreateContractDesktop({
    super.key,
    required this.onCreatePressed,
  });

  final ValueChanged<CreateContractData> onCreatePressed;

  @override
  State<StatefulWidget> createState() => _CreateContractState();

}

class _CreateContractState extends State<CreateContractDesktop> {

  final _formKey = GlobalKey<FormState>();

  final _singleLineController = TextEditingController();
  final _multiLineController = TextEditingController();

  @override
  Widget build(BuildContext context) {
    return Form(
      key: _formKey,
      child: Column(
        children: [
          const Text("Create Contract",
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
          TextFormField(
            controller: _multiLineController,
            textCapitalization: TextCapitalization.sentences,
            maxLines: null,
            decoration: const InputDecoration(
              labelText: 'Description',
              border: OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 16,),
          ElevatedButton(
            onPressed: () {
              if (_formKey.currentState!.validate()) {
                final data = CreateContractData(name: _singleLineController.text, description: _multiLineController.text);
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
