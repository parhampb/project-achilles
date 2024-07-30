import 'package:backoffice/components/create_contract/create_contract.dart';
import 'package:backoffice/pages/virtual_contracts/list/bloc.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

class VirtualContractsListPage extends StatefulWidget {

  const VirtualContractsListPage({
    super.key,
    required this.bloc,
    required this.virtualContractIdSelected
  });

  final VirtualContractsBloc bloc;
  final ValueChanged<String> virtualContractIdSelected;

  @override
  State<StatefulWidget> createState() => _VirtualContractsListPageState();
}

class _VirtualContractsListPageState extends State<VirtualContractsListPage> {

  @override
  void initState() {
    super.initState();
    widget.bloc.add(VirtualContractsListPageInitiated());
  }

  @override
  Widget build(BuildContext context) {
    return BlocConsumer<VirtualContractsBloc, VirtualContractsState>(
      bloc: widget.bloc,
      listener: (context, state) {
        if (state.contractIdCreated.isNotEmpty) {
          widget.virtualContractIdSelected(state.contractIdCreated);
        }
      },
      builder: (context, state) {
        return Scaffold(
          appBar: AppBar(
            title: const Text("Computed Contract Fields"),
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
                        widget.bloc.add(VirtualContractCreationRequest(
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
          body: Column(
            children: [
              if (state.contractsListLoading) const CircularProgressIndicator(),
              Expanded(
                child: ListView.builder(
                  itemBuilder: (context, index) {
                    final contract = state.contracts[index];
                    return Card(
                      clipBehavior: Clip.antiAliasWithSaveLayer,
                      child: ListTile(
                        title: Text(contract.name),
                        subtitle: Text(contract.description),
                        trailing: const Icon(Icons.arrow_forward),
                        onTap: () {
                          widget.virtualContractIdSelected(contract.id);
                        },
                      ),
                    );
                  },
                  itemCount: state.contracts.length,
                ),
              ),
            ],
          ),
        );
      }
    );
  }

}
