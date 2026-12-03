# SmartER 4.0 — educational simulation
Java 25, Maven, JavaFX, Spring Boot, PostgreSQL. Keep existing launch scripts and secrets. Stop old server and client, extract into project, run `mvn clean compile`, then `Start-SmartER.ps1` and `mvn javafx:run` in separate terminals.

## Demo
Search a province in Smart Transfer; select origin and Auto candidates. Dijkstra ranks up to nine nearby eligible candidates. Optional OSRM road matrix estimates driving time (no live traffic); map remains schematic. Confirm simulated transfer reserves one destination bed atomically and records history; it does not modify actual patient records. Capacity Center saves overrides to PostgreSQL; reload to see changes from other sessions. Disaster Center dry-run distributes synthetic patients, critical first, without modifying capacity. Transfer History refreshes and exports printable HTML (browser Save as PDF).

## Algorithms
Custom patient min heap insertion/removal O(log n), peek O(1); linked FIFO O(1) enqueue/dequeue; hash table expected O(1), worst O(n); linked list search O(n). TransferNetwork adjacency lists and Java PriorityQueue Dijkstra O((V+E) log E) with lazy duplicate entries, plus path reconstruction and sorting. Complete candidate graph O(V²), V<=10. Auto candidate sorting O(H log H). Disaster allocation O((H+P) log H) upper bound, batches by priority and site. Existing Analytics, PerformanceTest, HashPerformanceTest, LoadTest, OptimizationTest and TransferNetworkTest support comparison; run locally and record actual results, do not invent timings.

## Limits
OSM catalog partial and may contain duplicates or nonhospital entries; see OSM-CATALOG-LICENSE.txt. All capacities fictional. No clinical use. No actual patient transfers. Road service optional and may fail; fallback is straight-line, no driving time. Map tiles require internet. Capacity client uses synchronous local HTTP and may briefly block on failures. History limited to latest 500. No multi-instance patient manager guarantee. Full Java 25 Maven/DB/UI integration not tested in author environment. New tables sim_capacity and sim_transfer are created on demand; existing tables untouched.
