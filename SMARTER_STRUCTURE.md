# SmartER 5.0 — Kaynak kod rehberi

VS Code Explorer dosya gruplaması; Java package ve import yapısı değiştirilmez. 74 ana kaynak ve 1 test. target yalnızca Explorer görünümünde gizlenir.

## Dashboard.java
- LoginView.java
- EnrollmentView.java
- AdminView.java
- AnalyticsView.java
- HeapView.java
- HistoryView.java
- DisasterView.java
- SimulationView.java
- SmartTransferView.java
- TransferHistoryView.java
- TransferMap.java
- WorkspaceExtras.java
- UiFeedback.java
- UiLanguage.java
- CapacityCenter.java

## SmartERServer.java
- PatientController.java
- AuthController.java
- AdminController.java
- HospitalCatalogController.java
- StaffEnrollmentController.java
- SecurityConfig.java
- WebSocketConfig.java
- AdminInitializer.java
- PatientEventHandler.java

## HospitalManager.java
- ConcurrentHospitalManager.java
- Patient.java
- HospitalUser.java
- UserRole.java
- AuthService.java
- AdminService.java
- TransferOperations.java

## MyPriorityQueue.java
- MyQueue.java
- LinearPriorityQueue.java
- MyLinkedList.java
- PatientHashTable.java
- PatientNode.java

## TransferNetwork.java
- DisasterAllocation.java
- QueueEstimate.java

## DatabaseManager.java
- PatientRepository.java
- UserRepository.java
- AuditRepository.java

## IdentityService.java
- JwtService.java
- PasswordService.java
- TcKimlikValidator.java
- SessionGuard.java
- SessionManager.java

## ApiClient.java
- CatalogClient.java
- TransferOpsClient.java
- WebSocketClient.java

## HospitalCatalog.java
- HospitalDiscovery.java
- OfflineHospitalCatalog.java
- DemoCapacity.java
- HospitalSimulation.java
- SimulationCapacitySeed.java

## PerformanceTest.java
- HashPerformanceTest.java
- LoadTest.java
- OptimizationTest.java
- TransferNetworkTest.java
- HospitalSimulationTest.java
- DatabaseTest.java
- PersistenceTest.java
- LoginTest.java
- WebSocketTest.java

## Main.java


## Test
- src/test/java/StaffEnrollmentRulesTest.java

Ayarları geri almak için .vscode/settings.json dosyasının önceki sürümünü geri yükleyin veya eklenen ayarları kaldırın.
