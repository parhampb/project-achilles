import 'dart:convert';

import 'package:backoffice/auth/auth_provider.dart';
import 'package:backoffice/repository/segment_models.dart';
import 'package:http/http.dart' as http;

abstract class SegmentsRepository {
  Future<SegmentModel> getSegment(String segmentId);
  Future<List<SegmentModel>> getSegments();
  Future<String> createSegment({
    required String name,
    required String description,
  });
}

class SegmentsRepositoryImpl extends SegmentsRepository {

  SegmentsRepositoryImpl({
    required this.httpClient,
    required this.baseUrl,
    required this.authProvider,
  });

  final http.Client httpClient;
  final String baseUrl;
  final AuthProvider authProvider;

  @override
  Future<SegmentModel> getSegment(String segmentId) {
    // TODO: implement getSegment
    throw UnimplementedError();
  }

  @override
  Future<List<SegmentModel>> getSegments() async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/segments"), headers: {
      "Authorization": authProvider.getAuthToken(),
    });

    final List<SegmentModel> results = [];

    final body = jsonDecode(res.body);

    (body as List<dynamic>).forEach((item) {
      results.add(SegmentModel.fromJson(item as Map<String, dynamic>));
    });

    return results;
  }

  @override
  Future<String> createSegment({required String name, required String description}) async {
    final res = await httpClient.post(Uri.parse("$baseUrl/api/segments"),
      headers: {
        "Authorization": authProvider.getAuthToken(),
        "Content-Type": "application/json"
      },
      body: jsonEncode({
        'name': name,
        'description': description,
      }),
    );

    if (res.statusCode != 201) {
      throw Exception("something");
    }

    final body = jsonDecode(res.body);

    final segmentId = body["segmentId"] as String;

    return segmentId;
  }

}
