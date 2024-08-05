import 'dart:convert';

import 'package:backoffice/auth/auth_provider.dart';
import 'package:backoffice/repository/contract_models.dart';
import 'package:http/http.dart' as http;

abstract class ContractsRepository {
  Future<ContractModel> getContract(String contractId);
  Future<void> updateContractFields(String contractId, {
    List<ContractFieldModel> addedFields = const [],
    List<String> removedFields = const [],
    Map<String, String> renamedFields = const <String, String>{},
  });
  Future<List<ContractModel>> getContracts();
  Future<String> createContract({
    required String name,
    required String description,
  });

  Future<List<VirtualContractModel>> getVirtualContracts();
  Future<String> createVirtualContract({
    required String name,
    required String description,
  });
  Future<VirtualContractModel> getVirtualContract(String virtualContractId);
  Future<void> assignVirtualContractField(String virtualContractId, {
    required List<VirtualContractFieldModel> assignedFields,
  });
}

class ContractsRepositoryImpl extends ContractsRepository {

  ContractsRepositoryImpl({
    required this.httpClient,
    required this.baseUrl,
    required this.authProvider,
  });

  final http.Client httpClient;
  final String baseUrl;
  final AuthProvider authProvider;

  @override
  Future<ContractModel> getContract(String contractId) async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/contracts/$contractId"), headers: {
      "Authorization": authProvider.getAuthToken(),
    });

    final body = jsonDecode(res.body);

    final contract = ContractModel.fromJson(body as Map<String, dynamic>);

    return contract;
  }

  @override
  Future<void> updateContractFields(String contractId, {
    List<ContractFieldModel> addedFields = const [],
    List<String> removedFields = const [],
    Map<String, String> renamedFields = const <String, String>{},
  }) async {
    assert(addedFields.isNotEmpty || removedFields.isNotEmpty || renamedFields.isNotEmpty);

    await httpClient.patch(Uri.parse("$baseUrl/api/contracts/$contractId/fields"),
      headers: {
        "Authorization": authProvider.getAuthToken(),
        "Content-Type": "application/json"
      },
      body: jsonEncode({
        'addedFields': addedFields,
        'removedFields': removedFields,
        'renamedFields': renamedFields,
      }),
    );
  }

  @override
  Future<List<ContractModel>> getContracts() async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/contracts"), headers: {
      "Authorization": authProvider.getAuthToken(),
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

  @override
  Future<String> createContract({
    required String name,
    required String description,
  }) async {
    final res = await httpClient.post(Uri.parse("$baseUrl/api/contracts"),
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

    final contractId = body["contractId"] as String;

    return contractId;
  }

  @override
  Future<List<VirtualContractModel>> getVirtualContracts() async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/computed-contract-fields"), headers: {
      "Authorization": authProvider.getAuthToken(),
    });

    final List<VirtualContractModel> results = [];

    final body = jsonDecode(res.body);

    (body as List<dynamic>).forEach((item) {
      results.add(VirtualContractModel.fromJson(item as Map<String, dynamic>));
    });

    return results;
  }

  @override
  Future<String> createVirtualContract({
    required String name,
    required String description,
  }) async {
    final res = await httpClient.post(Uri.parse("$baseUrl/api/computed-contract-fields"),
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

    final contractId = body["contractComputedFieldId"] as String;

    return contractId;
  }

  @override
  Future<VirtualContractModel> getVirtualContract(String virtualContractId) async {
    final res = await httpClient.get(Uri.parse("$baseUrl/api/computed-contract-fields/$virtualContractId"), headers: {
      "Authorization": authProvider.getAuthToken(),
    });

    final body = jsonDecode(res.body);

    final contract = VirtualContractModel.fromJson(body as Map<String, dynamic>);

    return contract;
  }

  @override
  Future<void> assignVirtualContractField(String virtualContractId, {required List<VirtualContractFieldModel> assignedFields}) async {
    assert(assignedFields.isNotEmpty);

    await httpClient.post(Uri.parse("$baseUrl/api/computed-contract-fields/$virtualContractId/assign"),
      headers: {
        "Authorization": authProvider.getAuthToken(),
        "Content-Type": "application/json"
      },
      body: jsonEncode({
        'assignedFields': assignedFields,
      }),
    );
  }

}
