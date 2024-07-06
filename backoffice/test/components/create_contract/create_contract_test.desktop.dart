import 'package:backoffice/components/create_contract/create_contract.dart';
import 'package:backoffice/components/create_contract/create_contract.desktop.dart' as desktop;
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  int onCreatePressedHandlerCalledCount = 0;
  late CreateContractData createContractData;

  void onCreatePressedHandler(CreateContractData data) {
    onCreatePressedHandlerCalledCount++;
    createContractData = data;
  }

  setUp(() {
    onCreatePressedHandlerCalledCount = 0;
  });

  testWidgets("Given no inputs, when component shows up, 2 inputs and a button are present", (tester) async {
    final widget = desktop.CreateContract(
      onCreatePressed: onCreatePressedHandler,
    );

    await tester.pumpWidget(MaterialApp(home: Scaffold(body: widget),));

    expect(find.text("Create Contract"), findsOneWidget);
    expect(find.text("Name"), findsOneWidget);
    expect(find.text("Description"), findsOneWidget);
    expect(find.text("Create"), findsOneWidget);
  });

  testWidgets("Given empty name, when create button pressed, then show validation error for name input", (tester) async {
    final widget = desktop.CreateContract(
      onCreatePressed: onCreatePressedHandler,
    );

    await tester.pumpWidget(MaterialApp(home: Scaffold(body: widget),));
    
    await tester.tap(find.byType(ElevatedButton));
    await tester.pump();
    
    expect(find.text("Name is required"), findsOneWidget);
    expect(0, onCreatePressedHandlerCalledCount);
  });

  testWidgets("Given name and description, when create button pressed, then call on create pressed successfully", (tester) async {
    final widget = desktop.CreateContract(
      onCreatePressed: onCreatePressedHandler,
    );

    await tester.pumpWidget(MaterialApp(home: Scaffold(body: widget),));

    await tester.enterText(find.widgetWithText(TextFormField, "Name"), "TestA");
    await tester.enterText(find.widgetWithText(TextFormField, "Description"), "TestB");

    await tester.tap(find.byType(ElevatedButton));
    await tester.pump();

    expect(1, onCreatePressedHandlerCalledCount);
    expect(const CreateContractData(name: "TestA", description: "TestB"), createContractData);
  });

  testWidgets("Given name and no description, when create button pressed, then call on create pressed successfully", (tester) async {
    final widget = desktop.CreateContract(
      onCreatePressed: onCreatePressedHandler,
    );

    await tester.pumpWidget(MaterialApp(home: Scaffold(body: widget),));

    await tester.enterText(find.widgetWithText(TextFormField, "Name"), "TestA");

    await tester.tap(find.byType(ElevatedButton));
    await tester.pump();

    expect(1, onCreatePressedHandlerCalledCount);
    expect(const CreateContractData(name: "TestA", description: ""), createContractData);
  });
}
