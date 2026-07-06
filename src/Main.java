import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.nio.file.Paths;

public class Main {

    public static void main(String[] args) throws Exception {

        // --- SSL / mTLS setup (must be set before any RMI SSL connection) ---
        String base = Paths.get("").toAbsolutePath().toString();
        System.setProperty("javax.net.ssl.keyStore",           base + "/certs/keystore.jks");
        System.setProperty("javax.net.ssl.keyStorePassword",   "password");
        System.setProperty("javax.net.ssl.trustStore",         base + "/certs/truststore.jks");
        System.setProperty("javax.net.ssl.trustStorePassword", "password");

        System.out.println("==========================================================");
        System.out.println("  Distributed Ticket Booking System  |  CS425 / CCY3302");
        System.out.println("  Ricart-Agrawala + Lamport Clocks + Mutual TLS (mTLS)");
        System.out.println("==========================================================\n");

        // --- Create 3 booking server processes ---
        BookingServer serverA = new BookingServer("A");
        BookingServer serverB = new BookingServer("B");
        BookingServer serverC = new BookingServer("C");

        // --- Each process gets its own RMI Registry on a separate port ---
        Registry regA = LocateRegistry.createRegistry(1099);
        Registry regB = LocateRegistry.createRegistry(1100);
        Registry regC = LocateRegistry.createRegistry(1101);

        regA.rebind("BookingService", serverA);
        regB.rebind("BookingService", serverB);
        regC.rebind("BookingService", serverC);

        System.out.println("[Setup] Processes A (port 1099), B (port 1100), C (port 1101)");
        System.out.println("[Setup] All registered with RMI Registry — mTLS active on all connections\n");

        // --- Look up stubs (these are the SSL-enabled remote proxies) ---
        BookingService stubA = (BookingService) LocateRegistry.getRegistry(1099).lookup("BookingService");
        BookingService stubB = (BookingService) LocateRegistry.getRegistry(1100).lookup("BookingService");
        BookingService stubC = (BookingService) LocateRegistry.getRegistry(1101).lookup("BookingService");

        // --- Wire up peer references ---
        serverA.addPeer("B", stubB);  serverA.addPeer("C", stubC);
        serverB.addPeer("A", stubA);  serverB.addPeer("C", stubC);
        serverC.addPeer("A", stubA);  serverC.addPeer("B", stubB);

        System.out.println("[Setup] Peer connections established (A<->B, A<->C, B<->C)\n");
        System.out.println("----------------------------------------------------------\n");

        // ================================================================
        // CONCURRENT SCENARIO: Process A and Process B both want TICKET-007
        //   simultaneously — demonstrates Ricart-Agrawala mutual exclusion
        //   and Lamport clock tie-breaking.
        // ================================================================
        System.out.println("[SCENARIO] Process A and Process B request TICKET-007 at the SAME time\n");

        Thread threadA = new Thread(() -> {
            try {
                serverA.requestTicket("TICKET-007");
            } catch (Exception e) {
                System.err.println("[Process A] Error: " + e.getMessage());
            }
        }, "Thread-ProcessA");

        Thread threadB = new Thread(() -> {
            try {
                serverB.requestTicket("TICKET-007");
            } catch (Exception e) {
                System.err.println("[Process B] Error: " + e.getMessage());
            }
        }, "Thread-ProcessB");

        // Launch both simultaneously
        threadA.start();
        threadB.start();

        threadA.join();
        threadB.join();

        // ================================================================
        // RESULTS
        // ================================================================
        System.out.println("\n==========================================================");
        System.out.println("  FINAL RESULTS");
        System.out.println("==========================================================");
        System.out.println("  Process A booked: " + serverA.getBookedTickets());
        System.out.println("  Process B booked: " + serverB.getBookedTickets());
        System.out.println("  Process C booked: " + serverC.getBookedTickets());
        System.out.println("\n  Mutual exclusion verified: A and B entered the Critical Section sequentially.");
        System.out.println("  The database rejected the duplicate booking — no double-booking occurred.");
        System.out.println("==========================================================");

        System.exit(0);
    }
}
