import 'package:backoffice/components/create_contract/create_contract.dart';
import 'package:backoffice/pages/segments/list/bloc.dart';
import 'package:flutter/material.dart';
import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:go_router/go_router.dart';

class SegmentsListPage extends StatefulWidget {

  const SegmentsListPage({
    super.key,
    required this.bloc,
    required this.segmentIdSelected
  });

  final SegmentsListBloc bloc;
  final ValueChanged<String> segmentIdSelected;

  @override
  State<StatefulWidget> createState() => _VirtualContractsListPageState();
}

class _VirtualContractsListPageState extends State<SegmentsListPage> {

  @override
  void initState() {
    super.initState();
    widget.bloc.add(SegmentsListPageInitiated());
  }

  @override
  Widget build(BuildContext context) {
    return BlocConsumer<SegmentsListBloc, SegmentsListState>(
      bloc: widget.bloc,
      listener: (context, state) {
        if (state.segmentIdCreated.isNotEmpty) {
          widget.segmentIdSelected(state.segmentIdCreated);
        }
      },
      builder: (context, state) {
        return Scaffold(
          appBar: AppBar(
            title: const Text("Segments"),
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
                        widget.bloc.add(SegmentsCreationRequest(
                          segmentName: data.name,
                          segmentDescription: data.description,
                        ));
                        context.pop();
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
              if (state.segmentsListLoading) const CircularProgressIndicator(),
              Expanded(
                child: ListView.builder(
                  itemBuilder: (context, index) {
                    final segment = state.segments[index];
                    return Card(
                      clipBehavior: Clip.antiAliasWithSaveLayer,
                      child: ListTile(
                        title: Text(segment.name),
                        subtitle: Text(segment.description),
                        trailing: const Icon(Icons.arrow_forward),
                        onTap: () {
                          widget.segmentIdSelected(segment.id);
                        },
                      ),
                    );
                  },
                  itemCount: state.segments.length,
                ),
              ),
            ],
          ),
        );
      }
    );
  }

}
