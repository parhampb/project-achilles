import 'package:backoffice/repository/segments_repository.dart';
import 'package:equatable/equatable.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_bloc/flutter_bloc.dart';

sealed class SegmentsListEvent extends Equatable { }

final class SegmentsListPageInitiated extends SegmentsListEvent {
  @override
  List<Object?> get props => [];
}
final class SegmentsCreationRequest extends SegmentsListEvent {

  SegmentsCreationRequest({
    required this.segmentName,
    required this.segmentDescription,
  });

  final String segmentName;
  final String segmentDescription;

  @override
  List<Object?> get props => [segmentName, segmentDescription];
}

@immutable
final class SegmentsListState extends Equatable {
  const SegmentsListState({
    required this.segmentsListLoading,
    required this.segments,

    required this.segmentCreating,
    required this.segmentIdCreated,
  });

  SegmentsListState copy({
    bool? segmentsListLoading,
    List<SegmentsListing>? segments,
    bool? segmentCreating,
    String? segmentIdCreated,
  }) {
    return SegmentsListState(
      segmentsListLoading: segmentsListLoading ?? this.segmentsListLoading,
      segments: segments ?? this.segments,

      segmentCreating: segmentCreating ?? this.segmentCreating,
      segmentIdCreated: segmentIdCreated ?? this.segmentIdCreated,
    );
  }

  final bool segmentsListLoading;
  final List<SegmentsListing> segments;

  final bool segmentCreating;
  final String segmentIdCreated;

  @override
  List<Object?> get props => [segmentsListLoading, segments, segmentCreating, segmentIdCreated];
}

@immutable
final class SegmentsListing extends Equatable {
  const SegmentsListing({
    required this.id,
    required this.name,
    required this.description,
  });

  final String id;
  final String name;
  final String description;

  @override
  List<Object?> get props => [id, name, description];
}

class SegmentsListBloc extends Bloc<SegmentsListEvent, SegmentsListState> {

  SegmentsListBloc(
    SegmentsRepository segmentsRepository,
  ): super(SegmentsListState(
    segmentsListLoading: true,
    segments: List.empty(),
    segmentCreating: false,
    segmentIdCreated: "",
  )) {
    on<SegmentsListPageInitiated>((event, emit) async {
      final segmentsRes = await segmentsRepository.getSegments();

      final segments = segmentsRes.map<SegmentsListing>((item) {
        return SegmentsListing(
          id: item.id,
          name: item.name,
          description: item.description,
        );
      }).toList();

      emit(state.copy(
        segmentsListLoading: false,
        segments: segments,
      ));
    });

    on<SegmentsCreationRequest>((event, emit) async {
      emit(state.copy(
        segmentCreating: true,
      ));
      final segmentId = await segmentsRepository.createSegment(
        name: event.segmentName,
        description: event.segmentDescription,
      );

      emit(state.copy(
        segmentCreating: false,
        segmentIdCreated: segmentId,
      ));
    });
  }

}
