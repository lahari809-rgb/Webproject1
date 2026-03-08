import java.util.*;
/**
 * =============================================================================
 *  DSA.java  –  Hyderabad Smart Routing Engine (Terminal Version)
 *
 *  Covers all 4 Course Outcomes:
 *  CO1 – Dijkstra's shortest path (greedy algorithm, O((V+E) log V))
 *        + route distance calculation & sorting routes by distance
 *  CO2 – Adjacency List using Linked Lists to represent the road graph
 *        + path reconstruction using linked list chain
 *  CO3 – Priority Queue (Min-Heap) for Dijkstra's algorithm
 *        + Stack for path reconstruction (reverse traversal)
 *  CO4 – HashMap for node coordinates, distances, visited tracking
 *        + fast O(1) location lookup by name
 * =============================================================================
 */
public class DSA {

    static Scanner sc = new Scanner(System.in);

    // =========================================================================
    // CO4 – HashMap: Node name → [latitude, longitude]
    //        O(1) average lookup by location name
    // =========================================================================
    static Map<String, double[]> NODES = new HashMap<>();

    // =========================================================================
    // CO2 – Adjacency List using HashMap of LinkedLists
    //        Represents road graph: node → list of (neighbor, distance_km)
    // =========================================================================
    static Map<String, LinkedList<Edge>> graph = new HashMap<>();

    // Edge class for adjacency list
    static class Edge {
        String to;
        double distance; // km
        String roadType; // "highway", "arterial", "local"
        Edge(String to, double distance, String roadType) {
            this.to = to; this.distance = distance; this.roadType = roadType;
        }
    }

    // Transport modes with speed (km/h), fuel efficiency (km/L), cost per km
    static final String[]   MODES        = {"Car",   "Bike",  "Bus",   "Auto",  "Walk"};
    static final double[]   SPEED_KMH    = {45,       50,      25,      30,      5   };
    static final double[]   FUEL_EFF     = {12,       40,       0,       0,       0  }; // 0 = no fuel
    static final double[]   COST_PER_KM  = {8,        4,       1.5,     12,       0  };
    static final double     FUEL_PRICE   = 102.0; // Rs per litre

    public static void main(String[] args) {
        buildGraph();
        printBanner();

        while (true) {
            System.out.println("\n╔══════════════════════════════════════════════════╗");
            System.out.println("║         HYDERABAD SMART ROUTING ENGINE           ║");
            System.out.println("╠══════════════════════════════════════════════════╣");
            System.out.println("║  1. Find Routes (Fastest + Alternate + Highway)  ║");
            System.out.println("║  2. Show All Locations                           ║");
            System.out.println("║  3. Exit                                         ║");
            System.out.println("╚══════════════════════════════════════════════════╝");
            System.out.print("Choice: ");
            int choice = readInt();
            switch (choice) {
                case 1 -> findRoutes();
                case 2 -> showLocations();
                case 3 -> { System.out.println("\nGoodbye! Safe travels! 🚗"); return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }
    // =========================================================================
    //  MAIN ROUTE FINDER
    // =========================================================================
    static void findRoutes() {
        showLocations();
        System.out.print("\nEnter your current location: ");
        String from = sc.nextLine().trim().toLowerCase();
        System.out.print("Enter your destination     : ");
        String to = sc.nextLine().trim().toLowerCase();
        if (!NODES.containsKey(from)) { System.out.println("❌ Location '" + from + "' not found!"); return; }
        if (!NODES.containsKey(to))   { System.out.println("❌ Location '" + to   + "' not found!"); return; }
        if (from.equals(to))          { System.out.println("❌ Start and destination are the same!"); return; }
        System.out.println("\n⏳ Calculating routes from [" + capitalize(from) + "] to [" + capitalize(to) + "]...\n");
        // CO1 + CO3: Run Dijkstra with different strategies
        RouteResult fastest   = dijkstra(from, to, "fastest");
        RouteResult alternate = dijkstra(from, to, "alternate");
        RouteResult highway   = dijkstra(from, to, "highway");
        if (fastest == null) { System.out.println("❌ No route found between these locations!"); return; }
        // CO1: Sort routes by distance using insertion sort
        RouteResult[] routes = {fastest, alternate, highway};
        sortRoutesByDistance(routes);
        // Display all routes
        printSeparator('═', 60);
        System.out.println("  ROUTES FROM " + capitalize(from).toUpperCase() + " → " + capitalize(to).toUpperCase());
        printSeparator('═', 60);
        for (RouteResult r : routes) {
            if (r != null) printRouteDetails(r);
        }
    }
    // =========================================================================
    //  CO1 + CO3: Dijkstra's Algorithm with Priority Queue (Min-Heap)
    //  Time Complexity: O((V + E) log V)
    //  Strategy: "fastest"=minimize distance, "alternate"=avoid highways,
    //            "highway"=prefer highways
    // =========================================================================
    static RouteResult dijkstra(String start, String end, String strategy) {
        // CO4: HashMaps for distance tracking and visited set
        Map<String, Double> dist     = new HashMap<>();
        Map<String, String> prev     = new HashMap<>();
        Set<String>         visited  = new HashSet<>();
        // Initialize all distances to infinity
        for (String node : NODES.keySet()) dist.put(node, Double.MAX_VALUE);
        dist.put(start, 0.0);
        // CO3: Priority Queue (Min-Heap) — [cost, nodeName]
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[0]));
        // We store node as index; use parallel string list
        Map<Integer, String> idxToNode = new HashMap<>();
        Map<String, Integer> nodeToIdx = new HashMap<>();
        int idx = 0;
        for (String node : NODES.keySet()) { nodeToIdx.put(node, idx); idxToNode.put(idx, node); idx++; }
        pq.offer(new double[]{0.0, nodeToIdx.get(start)});
        while (!pq.isEmpty()) {
            double[] curr = pq.poll();
            double   cost = curr[0];
            String   u    = idxToNode.get((int) curr[1]);
            if (visited.contains(u)) continue;
            visited.add(u);
            if (u.equals(end)) break;
            LinkedList<Edge> neighbors = graph.getOrDefault(u, new LinkedList<>());
            for (Edge e : neighbors) {
                if (visited.contains(e.to)) continue;
                // CO1: Weight adjustment based on strategy
                double weight = e.distance;
                if      (strategy.equals("alternate") && e.roadType.equals("highway"))  weight *= 2.5;
                else if (strategy.equals("highway")   && e.roadType.equals("highway"))  weight *= 0.5;
                else if (strategy.equals("highway")   && e.roadType.equals("local"))    weight *= 1.8;
                double newDist = dist.get(u) + weight;
                if (newDist < dist.get(e.to)) {
                    dist.put(e.to, newDist);
                    prev.put(e.to, u);
                    pq.offer(new double[]{newDist, nodeToIdx.get(e.to)});
                }
            }
        }

        if (!prev.containsKey(end) && !start.equals(end)) return null;

        // CO3: Stack for path reconstruction (reverse traversal)
        Stack<String> stack = new Stack<>();
        String cur = end;
        while (cur != null) { stack.push(cur); cur = prev.get(cur); }

        // CO2: Build path as LinkedList
        LinkedList<String> path = new LinkedList<>();
        while (!stack.isEmpty()) path.add(stack.pop());

        // Calculate actual distance (not weighted)
        double actualDist = calcActualDistance(path);

        String label = strategy.equals("fastest") ? "Fastest Route" :
                       strategy.equals("alternate") ? "Alternate Route" : "Highway Route";
        String badge = strategy.equals("fastest") ? "Recommended" :
                       strategy.equals("alternate") ? "Fewer Highways" : "Major Roads";

        return new RouteResult(label, badge, path, actualDist, strategy);
    }
    // =========================================================================
    //  CO2: Calculate actual distance by traversing the path LinkedList
    // =========================================================================
    static double calcActualDistance(LinkedList<String> path) {
        double total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            Map<String,double[]> pth = null;
            String a = path.get(i);
            double[] b = pth.get(i + 1);
            for (Edge e : graph.getOrDefault(a, new LinkedList<>())) {
                if (e.to.equals(b)) { total += e.distance; break; }
            }
        }
        return Math.round(total * 10.0) / 10.0;
    } 
    // =========================================================================
    //  CO1: Insertion Sort – sort routes by distance ascending
    // =========================================================================
    static void sortRoutesByDistance(RouteResult[] routes) {
        for (int i = 1; i < routes.length; i++) {
            RouteResult key = routes[i];
            int j = i - 1;
            while (j >= 0 && routes[j] != null && key != null && routes[j].distance > key.distance) {
                routes[j + 1] = routes[j];
                j--;
            }
            routes[j + 1] = key;
        }
    }
    // =========================================================================
    //  DISPLAY: Print full route details with transport options
    // =========================================================================
    static void printRouteDetails(RouteResult r) {
        printSeparator('─', 60);
        System.out.printf("  %-20s [%-15s]   %.1f km%n", r.label, r.badge, r.distance);
        printSeparator('─', 60);

        // CO2: Traverse LinkedList path
        System.out.print("  ROUTE PATH: ");
        StringBuilder pathStr = new StringBuilder();
        for (int i = 0; i < r.path.size(); i++) {
            pathStr.append(capitalize(r.path.get(i)));
            if (i < r.path.size() - 1) {
                double segDist = getSegmentDistance(r.path.get(i), r.path.get(i+1));
                pathStr.append(String.format(" →(%.1fkm)→ ", segDist));
            }
        }
        // Word-wrap path at 56 chars
        String ps = pathStr.toString();
        while (ps.length() > 56) {
            int cut = ps.lastIndexOf("→", 56);
            if (cut < 0) cut = 56;
            System.out.println(ps.substring(0, cut + 1));
            System.out.print("              ");
            ps = ps.substring(cut + 1).trim();
        }
        System.out.println(ps);

        System.out.println();
        System.out.println("  TRANSPORT OPTIONS:");
        System.out.printf("  %-6s %-12s %-12s %-10s%n", "Mode", "Time", "Fuel", "Cost");
        printSeparator('·', 50);

        for (int i = 0; i < MODES.length; i++) {
            double timeHr   = r.distance / SPEED_KMH[i];
            String timeStr  = formatTime(timeHr);
            String fuelStr  = FUEL_EFF[i] > 0
                ? String.format("%.2f L (Rs.%d)", r.distance / FUEL_EFF[i],
                    Math.round(r.distance / FUEL_EFF[i] * FUEL_PRICE))
                : "-";
            String costStr  = COST_PER_KM[i] > 0
                ? String.format("Rs.%.0f", r.distance * COST_PER_KM[i])
                : "Free";
            System.out.printf("  %-6s %-12s %-22s %-10s%n",
                MODES[i], timeStr, fuelStr, costStr);
        }
        System.out.println();
    }

    static double getSegmentDistance(String a, String b) {
        for (Edge e : graph.getOrDefault(a, new LinkedList<>()))
            if (e.to.equals(b)) return e.distance;
        return 0;
    }

    static String formatTime(double hours) {
        int h = (int) hours;
        int m = (int) Math.round((hours - h) * 60);
        if (h == 0) return m + " min";
        return h + "h " + m + "m";
    }

    // =========================================================================
    //  RouteResult: stores one route's data
    // =========================================================================
    static class RouteResult {
        String label, badge, strategy;
        LinkedList<String> path; // CO2: LinkedList
        double distance;
        RouteResult(String label, String badge, LinkedList<String> path, double distance, String strategy) {
            this.label=label; this.badge=badge; this.path=path;
            this.distance=distance; this.strategy=strategy;
        }
    }

    // =========================================================================
    //  Show all available locations
    // =========================================================================
    static void showLocations() {
        System.out.println("\n  Available Locations:");
        printSeparator('─', 60);
        List<String> locs = new ArrayList<>(NODES.keySet());
        Collections.sort(locs);
        int col = 0;
        for (String loc : locs) {
            System.out.printf("  %-22s", capitalize(loc));
            if (++col % 3 == 0) System.out.println();
        }
        if (col % 3 != 0) System.out.println();
        printSeparator('─', 60);
    }

    // =========================================================================
    //  Utility helpers
    // =========================================================================
    static void printSeparator(char c, int len) {
        System.out.println("  " + String.valueOf(c).repeat(len));
    }

    static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] words = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        return sb.toString().trim();
    }

    static int readInt() {
        while (true) {
            try { return Integer.parseInt(sc.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.print("  Enter a valid number: "); }
        }
    }

    static void printBanner() {
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║       HYDERABAD SMART ROUTING ENGINE  v1.0           ║");
        System.out.println("║  CO1:Dijkstra+Sort  CO2:LinkedList  CO3:Heap+Stack   ║");
        System.out.println("║  CO4:HashMap Lookup  •  40+ Locations                ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
    }

    // =========================================================================
    //  CO2 + CO4: Build Graph — Adjacency List (LinkedList) + HashMap coords
    //  addEdge creates bidirectional edges
    // =========================================================================
    static void buildGraph() {
        // Register all nodes (CO4: HashMap)
        String[][] nodeData = {
            {"kukatpally","17.4849","78.3997"}, {"miyapur","17.4973","78.3612"},
            {"bachupally","17.5406","78.3773"}, {"kondapur","17.4600","78.3615"},
            {"gachibowli","17.4401","78.3489"}, {"hitech city","17.4435","78.3772"},
            {"madhapur","17.4504","78.3908"},   {"jubilee hills","17.4318","78.4071"},
            {"banjara hills","17.4156","78.4483"},{"khairatabad","17.4235","78.4569"},
            {"ameerpet","17.4374","78.4482"},   {"sr nagar","17.4564","78.4218"},
            {"kphb","17.4947","78.3893"},       {"kuk","17.4818","78.3880"},
            {"secunderabad","17.4399","78.4983"},{"begumpet","17.4432","78.4681"},
            {"paradise","17.4432","78.4749"},   {"charminar","17.3616","78.4747"},
            {"abids","17.3850","78.4867"},      {"nampally","17.3837","78.4741"},
            {"malakpet","17.3700","78.4947"},   {"dilsukhnagar","17.3686","78.5269"},
            {"lb nagar","17.3492","78.5527"},   {"uppal","17.4050","78.5590"},
            {"habsiguda","17.4132","78.5390"},  {"tarnaka","17.4326","78.5326"},
            {"malkajgiri","17.4580","78.5201"}, {"alwal","17.4890","78.5010"},
            {"kompally","17.5406","78.4773"},   {"medchal","17.6270","78.4810"},
            {"chandanagar","17.4946","78.3326"},{"nizampet","17.5131","78.3914"},
            {"bowenpally","17.4713","78.4756"}, {"trimulgherry","17.4600","78.5239"},
            {"ghatkesar","17.4527","78.6870"},  {"hayathnagar","17.3341","78.6019"},
            {"shamshabad","17.2403","78.4294"}, {"rajendranagar","17.3278","78.4108"},
            {"mehdipatnam","17.3930","78.4390"},{"tolichowki","17.4080","78.4170"},
            {"manikonda","17.4020","78.3880"},  {"nanakramguda","17.4275","78.3672"}
        };
        for (String[] n : nodeData) NODES.put(n[0], new double[]{Double.parseDouble(n[1]), Double.parseDouble(n[2])});

        // Build adjacency list (CO2: LinkedList per node)
        // Format: addEdge(from, to, distanceKm, roadType)
        // roadType: "highway", "arterial", "local"

        // Northwest corridor
        addEdge("chandanagar","miyapur",3.1,"arterial");
        addEdge("miyapur","kukatpally",3.5,"arterial");
        addEdge("miyapur","bachupally",5.8,"arterial");
        addEdge("miyapur","kondapur",5.2,"arterial");
        addEdge("kukatpally","kphb",1.8,"local");
        addEdge("kukatpally","kuk",2.1,"local");
        addEdge("kukatpally","nizampet",3.2,"local");
        addEdge("kphb","kuk",1.2,"local");
        addEdge("kuk","sr nagar",4.2,"arterial");
        addEdge("bachupally","kompally",4.8,"arterial");
        addEdge("bachupally","nizampet",3.1,"local");
        addEdge("nizampet","bachupally",3.1,"local");
        addEdge("kompally","medchal",6.5,"highway");
        addEdge("kompally","alwal",4.2,"arterial");
        addEdge("alwal","malkajgiri",4.5,"arterial");
        addEdge("alwal","bowenpally",5.1,"arterial");

        // IT corridor / West
        addEdge("kondapur","gachibowli",3.8,"arterial");
        addEdge("kondapur","hitech city",3.1,"arterial");
        addEdge("kondapur","jubilee hills",4.9,"arterial");
        addEdge("gachibowli","hitech city",2.8,"highway");
        addEdge("gachibowli","nanakramguda",2.1,"local");
        addEdge("gachibowli","manikonda",3.5,"local");
        addEdge("hitech city","madhapur",2.4,"arterial");
        addEdge("hitech city","jubilee hills",3.2,"arterial");
        addEdge("madhapur","sr nagar",2.3,"arterial");
        addEdge("madhapur","ameerpet",3.8,"arterial");
        addEdge("jubilee hills","banjara hills",3.8,"arterial");
        addEdge("jubilee hills","kondapur",4.9,"arterial");
        addEdge("banjara hills","khairatabad",2.5,"arterial");
        addEdge("banjara hills","jubilee hills",3.8,"arterial");
        addEdge("banjara hills","tolichowki",3.2,"local");
        addEdge("tolichowki","mehdipatnam",2.1,"local");
        addEdge("mehdipatnam","khairatabad",2.8,"arterial");
        addEdge("manikonda","tolichowki",2.5,"local");
        addEdge("nanakramguda","manikonda",2.8,"local");

        // Central corridor
        addEdge("sr nagar","ameerpet",2.3,"arterial");
        addEdge("ameerpet","khairatabad",2.5,"arterial");
        addEdge("ameerpet","begumpet",3.1,"arterial");
        addEdge("khairatabad","nampally",1.4,"local");
        addEdge("khairatabad","begumpet",3.2,"arterial");
        addEdge("nampally","abids",3.5,"arterial");
        addEdge("abids","charminar",3.5,"arterial");
        addEdge("abids","malakpet",2.8,"local");
        addEdge("nampally","mehdipatnam",3.1,"local");

        // East corridor
        addEdge("begumpet","secunderabad",2.8,"arterial");
        addEdge("begumpet","paradise",1.2,"local");
        addEdge("paradise","secunderabad",1.5,"local");
        addEdge("secunderabad","bowenpally",3.5,"arterial");
        addEdge("secunderabad","malkajgiri",4.2,"arterial");
        addEdge("secunderabad","trimulgherry",3.8,"arterial");
        addEdge("malkajgiri","trimulgherry",3.1,"local");
        addEdge("trimulgherry","habsiguda",2.9,"local");
        addEdge("trimulgherry","tarnaka",3.2,"arterial");
        addEdge("tarnaka","habsiguda",1.8,"local");
        addEdge("habsiguda","uppal",3.5,"arterial");
        addEdge("uppal","ghatkesar",8.2,"highway");
        addEdge("uppal","dilsukhnagar",3.8,"arterial");
        addEdge("dilsukhnagar","lb nagar",4.2,"arterial");
        addEdge("dilsukhnagar","malakpet",3.1,"local");
        addEdge("lb nagar","hayathnagar",5.8,"arterial");

        // South corridor
        addEdge("malakpet","charminar",2.1,"local");
        addEdge("charminar","abids",3.5,"arterial");
        addEdge("charminar","mehdipatnam",5.5,"arterial");
        addEdge("rajendranagar","mehdipatnam",4.2,"arterial");
        addEdge("rajendranagar","shamshabad",8.5,"highway");
        addEdge("mehdipatnam","rajendranagar",4.2,"arterial");
        addEdge("manikonda","rajendranagar",5.1,"arterial");

        // Outer Ring Road (highway connections)
        addEdge("gachibowli","shamshabad",22.0,"highway");
        addEdge("shamshabad","rajendranagar",8.5,"highway");
        addEdge("ghatkesar","uppal",8.2,"highway");
        addEdge("medchal","kompally",6.5,"highway");
        addEdge("kompally","bowenpally",7.8,"highway");
        addEdge("bowenpally","alwal",5.1,"highway");
    }

    /**
     * CO2: Add bidirectional edge to adjacency list (LinkedList)
     * Each node maps to a LinkedList of Edge objects
     */
    static void addEdge(String a, String b, double dist, String type) {
        graph.computeIfAbsent(a, k -> new LinkedList<>()).add(new Edge(b, dist, type));
        graph.computeIfAbsent(b, k -> new LinkedList<>()).add(new Edge(a, dist, type));
    }
}
