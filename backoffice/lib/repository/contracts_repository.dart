import 'dart:convert';

import 'package:backoffice/repository/models.dart';
import 'package:http/http.dart' as http;

class ContractsRepository {

  const ContractsRepository({
    required this.httpClient,
    required this.baseUrl,
  });

  final http.Client httpClient;
  final String baseUrl;

  Future<List<ContractModel>> getContracts() async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/contracts"), headers: {
      "Authorization": "Fake token",
    });

    if (res.statusCode != 200) {
      throw Exception("something");
    }

    final List<ContractModel> results = [];

    final body = jsonDecode(res.body);

    (body as List<dynamic>).forEach((item) {
      results.add(ContractModel.fromJson(item as Map<String, dynamic>));
    });

    return results;
  }

}
