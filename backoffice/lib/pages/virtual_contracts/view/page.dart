import 'package:backoffice/components/create_contract_field/create_contract_field.dart';
import 'package:backoffice/pages/virtual_contracts/view/bloc.dart';
import 'package:backoffice/repository/contract_models.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:go_router/go_router.dart';

class VirtualContractViewPage extends StatelessWidget {

  const VirtualContractViewPage({
    super.key,
    required this.bloc,
  });

  final VirtualContractViewBloc bloc;

  @override
  Widget build(BuildContext context) {
    return BlocBuilder<VirtualContractViewBloc, VirtualContractViewState>(
      bloc: bloc..add(VirtualContractViewPageInitiated()),
      builder: (context, state) {
        return Scaffold(
          appBar: AppBar(
            title: Text(state.virtualContractName),
          ),
          floatingActionButton: FloatingActionButton.small(
            onPressed: () {
              bloc.add(VirtualContractViewLoadAvailableContractFields());
              final normalisedAvailableContracts = <ContractModel>[];
              state.availableContracts.forEach((contract) {
                contract.fields.forEach((contractField) {
                  normalisedAvailableContracts.add(ContractModel(id: contract.id, name: contract.name, description: contract.description, fields: [contractField]));
                });
              });
              showModalBottomSheet(
                context: context,
                builder: (context) {
                  return Padding(
                    padding: const EdgeInsets.all(16),
                    child: ListView.builder(
                      itemBuilder: (context, index) {
                        final contract = normalisedAvailableContracts[index];
                        return Card(
                          clipBehavior: Clip.antiAliasWithSaveLayer,
                          child: ListTile(
                            title: Text("${contract.name} -- ${contract.fields[0].name}"),
                            subtitle: Text("type: ${contract.fields[0].type.name} -- Contract Id: ${contract.id}"),
                            trailing: const Icon(Icons.add),
                            onTap: () {
                              bloc.add(VirtualContractViewAddNewField(contractId: contract.id, field: ContractFieldModel(name: contract.fields[0].name, type: contract.fields[0].type), priority: 10));
                              context.pop();
                            },
                          ),
                        );
                      },
                      itemCount: normalisedAvailableContracts.length,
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
                  child: Text(state.virtualContractDescription),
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
                      final virtualContractField = state.virtualContractFields[index];
                      return Card(
                        clipBehavior: Clip.antiAliasWithSaveLayer,
                        child: ListTile(
                          title: Text("${virtualContractField.field.name} -- ${virtualContractField.field.type.name}"),
                          subtitle: Text("Priority: ${virtualContractField.priority} -- Contract Id: ${virtualContractField.contractId}"),
                          trailing: const Icon(Icons.edit),
                          onTap: () {

                          },
                        ),
                      );
                    },
                    itemCount: state.virtualContractFields.length,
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