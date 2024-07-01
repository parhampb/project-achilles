
import 'package:backoffice/components/standard_page/standard_page.dart';
import 'package:backoffice/pages/contracts/contracts_list/bloc.dart';
import 'package:backoffice/repository/contracts_repository.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

class ContractsListPage extends StatefulWidget {

  const ContractsListPage({
    required this.contractsRepository,
    required this.contractIdSelected,
  });

  final ContractsRepository contractsRepository;
  final ValueChanged<String> contractIdSelected;

  @override
  State<StatefulWidget> createState() {
    return _ContractsListPageState();
  }

}

class _ContractsListPageState extends State<ContractsListPage> {
  @override
  Widget build(BuildContext context) {
    return StandardPage(
      title: "Contracts",
      pageBody: BlocProvider(
        create: (_) => ContractsListBloc(widget.contractsRepository)..add(ContractsListStarted()),
        child: BlocBuilder<ContractsListBloc, ContractsListState>(
          builder: (context, state) {
            final List<Widget> widgets = [];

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
            
            if (state.loading) {
              widgets.add(const CircularProgressIndicator(),);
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