import 'package:backoffice/components/create_contract_field/create_contract_field.dart';
import 'package:backoffice/pages/contracts/contract_view/bloc.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:go_router/go_router.dart';

class ContractViewPage extends StatefulWidget {

  const ContractViewPage({
    super.key,
    required this.bloc,
  });

  final ContractViewBloc bloc;

  @override
  State<StatefulWidget> createState() => _ContractViewPageState();
}

class _ContractViewPageState extends State<ContractViewPage> {

  @override
  Widget build(BuildContext context) {
    return BlocBuilder<ContractViewBloc, ContractViewState>(
      bloc: widget.bloc..add(ContractViewPageInitiated()),
        builder: (context, state) {
          return Scaffold(
            appBar: AppBar(
              title: Text(state.contractName),
            ),
            floatingActionButton: FloatingActionButton.small(
              onPressed: () {
                showModalBottomSheet(
                  context: context,
                  builder: (context) {
                    return Padding(
                      padding: const EdgeInsets.all(16),
                      child: CreateContractField(
                        onCreatePressed: (data) {
                          widget.bloc.add(ContractViewAddNewField(fieldName: data.name, fieldType: data.type));
                          context.pop();
                        },
                      ),
                    );
                  },
                );
              },
              child: const Icon(Icons.add),
            ),
            body: Padding(
              padding: const EdgeInsets.fromLTRB(16.0, 8.0, 16.0, 8.0),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.baseline,
                textBaseline: TextBaseline.alphabetic,
                children: [
                  const Text("Description",
                    style: TextStyle(
                      fontSize: 24,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 8,),
                  Padding(
                    padding: const EdgeInsets.only(left: 8.0),
                    child: Text(state.contractDescription),
                  ),
                  const SizedBox(height: 16,),
                  const Text("Fields",
                    style: TextStyle(
                      fontSize: 24,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 8,),
                  Expanded(
                    child: ListView.builder(
                      itemBuilder: (context, index) {
                        final contractField = state.contractFields[index];
                        return Card(
                          clipBehavior: Clip.antiAliasWithSaveLayer,
                          child: ListTile(
                            title: Text(contractField.name),
                            subtitle: Text(contractField.type.name),
                            trailing: const Icon(Icons.edit),
                            onTap: () {

                            },
                          ),
                        );
                      },
                      itemCount: state.contractFields.length,
                    ),
                  ),
                ],
              ),
            ),
          );
        },
      );
  }

}
