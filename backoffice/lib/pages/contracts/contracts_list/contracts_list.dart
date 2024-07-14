import 'package:backoffice/components/create_contract/create_contract.dart';
import 'package:backoffice/pages/contracts/contracts_list/bloc.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

class ContractsListPage extends StatefulWidget {

  const ContractsListPage({
    super.key,
    required this.contractsBloc,
    required this.contractIdSelected,
  });

  final ContractsBloc contractsBloc;
  final ValueChanged<String> contractIdSelected;

  @override
  State<StatefulWidget> createState() {
    return _ContractsListPageState();
  }

}

class _ContractsListPageState extends State<ContractsListPage> {

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text("Contracts"),
      ),
      floatingActionButton: FloatingActionButton.small(
        onPressed: () {
          showModalBottomSheet(
            context: context,
            builder: (context) {
              return Padding(
                padding: const EdgeInsets.all(16),
                child: CreateContract(
                  onCreatePressed: (data) {
                    widget.contractsBloc.add(ContractCreationRequest(
                      contractName: data.name,
                      contractDescription: data.description,
                    ));
                  },
                ),
              );
            },
          );
        },
        child: const Icon(Icons.add),
      ),
      body: BlocProvider(
        create: (_) => widget.contractsBloc..add(ContractsListPageInitiated()),
        child: BlocBuilder<ContractsBloc, ContractsState>(
          builder: (context, state) {
            final List<Widget> widgets = [];

            if (state.contractIdCreated.isNotEmpty) {
              widget.contractIdSelected(state.contractIdCreated);
            }

            if (state.contractsListLoading || state.contractCreating) {
              return const Column(
                children: [
                  CircularProgressIndicator(),
                ],
              );
            }

            if (state.contracts.isNotEmpty) {
              return
                ListView.builder(
                  itemBuilder: (context, index) {
                    final contract = state.contracts[index];
                    return Card(
                      clipBehavior: Clip.antiAliasWithSaveLayer,
                      child: ListTile(
                        title: Text(contract.name),
                        subtitle: Text(contract.description),
                        trailing: const Icon(Icons.arrow_forward),
                        onTap: () {
                          widget.contractIdSelected(contract.id);
                        },
                      ),
                    );
                  },
                  itemCount: state.contracts.length,
                );
            }
            
            return Column(
              children: widgets,
            );
          },
        ),
      )
    );
  }

}