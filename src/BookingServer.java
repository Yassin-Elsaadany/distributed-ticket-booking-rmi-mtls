import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import javax.rmi.ssl.SslRMIClientSocketFactory;
import javax.rmi.ssl.SslRMIServerSocketFactory;

public class BookingServer extends UnicastRemoteObject implements BookingService {

    public enum State { RELEASED, WANTED, HELD }

    private final String processId;
    private volatile State state = State.RELEASED;
    private final LamportClock clock = new LamportClock();
    private volatile int myRequestTimestamp = 0;
    private volatile CountDownLatch replyLatch;
    private final List<String> deferredQueue = new ArrayList<>();
    private final Map<String, BookingService> peers = new HashMap<>();
    private final List<String> bookedTickets = new ArrayList<>();
    private volatile String currentTicketId;

    public BookingServer(String processId) throws RemoteException {
        // Export with mTLS: needClientAuth=true means both sides must present a certificate
        super(0,
              new SslRMIClientSocketFactory(),
              new SslRMIServerSocketFactory(null, null, true));
        this.processId = processId;
    }

    public void addPeer(String id, BookingService peer) {
        peers.put(id, peer);
    }

    // Called by the application layer when this process wants to book a ticket
    public void requestTicket(String ticketId) throws Exception {
        int myTs;
        synchronized (this) {
            currentTicketId = ticketId;
            myTs = clock.tick();
            myRequestTimestamp = myTs;
            state = State.WANTED;
            replyLatch = new CountDownLatch(peers.size());
        }

        System.out.printf("[Process %s] STATE -> WANTED | ticket='%s' | ts=%d%n",
                processId, ticketId, myTs);

        // Multicast REQUEST <ts, processId> to all other processes
        for (Map.Entry<String, BookingService> entry : peers.entrySet()) {
            System.out.printf("[Process %s] -> REQUEST <%d, %s> to Process %s%n",
                    processId, myTs, processId, entry.getKey());
            entry.getValue().receiveRequest(myTs, processId, ticketId);
        }

        System.out.printf("[Process %s] Waiting for %d REPLY messages...%n",
                processId, peers.size());
        replyLatch.await();

        enterCriticalSection();
    }

    // ---- Remote methods called by other processes via RMI ----

    @Override
    public void receiveRequest(int timestamp, String fromId, String ticketId) throws RemoteException {
        clock.update(timestamp);

        boolean shouldReply;
        synchronized (this) {
            switch (state) {
                case RELEASED:
                    // Idle: reply immediately
                    shouldReply = true;
                    System.out.printf("[Process %s] RELEASED -> Replying immediately to %s%n",
                            processId, fromId);
                    break;

                case HELD:
                    // Currently in CS: always defer
                    shouldReply = false;
                    deferredQueue.add(fromId);
                    System.out.printf("[Process %s] HELD -> Deferring reply to %s%n",
                            processId, fromId);
                    break;

                default: // WANTED
                    // Ricart-Agrawala: incoming wins if it has lower timestamp,
                    // or same timestamp but higher priority (A > B > C)
                    boolean incomingWins = (timestamp < myRequestTimestamp)
                            || (timestamp == myRequestTimestamp
                                && priority(fromId) > priority(processId));
                    shouldReply = incomingWins;

                    if (!shouldReply) {
                        deferredQueue.add(fromId);
                        System.out.printf(
                            "[Process %s] WANTED -> Deferring %s (my ts=%d, their ts=%d)%n",
                            processId, fromId, myRequestTimestamp, timestamp);
                    } else {
                        System.out.printf(
                            "[Process %s] WANTED -> Replying to %s (their ts=%d beats my ts=%d)%n",
                            processId, fromId, timestamp, myRequestTimestamp);
                    }
                    break;
            }
        }

        // Make remote call OUTSIDE synchronized block to prevent deadlock
        if (shouldReply) {
            peers.get(fromId).receiveReply(processId);
        }
    }

    @Override
    public void receiveReply(String fromId) throws RemoteException {
        clock.tick();
        CountDownLatch latch = replyLatch;
        if (latch != null) {
            latch.countDown();
            System.out.printf("[Process %s] <- REPLY from %s (still waiting for: %d)%n",
                    processId, fromId, latch.getCount());
        }
    }

    // ---- Critical Section ----

    private void enterCriticalSection() throws Exception {
        synchronized (this) {
            state = State.HELD;
        }
        System.out.printf("%n[Process %s] *** ENTERING Critical Section — booking '%s' ***%n",
                processId, currentTicketId);

        Thread.sleep(400); // Simulate database write time

        // Check availability inside the Critical Section — prevents double-booking.
        boolean success = BookingDatabase.book(currentTicketId);
        synchronized (this) {
            if (success) {
                String record = String.format("'%s' booked by Process %s (logical time=%d)",
                        currentTicketId, processId, clock.get());
                bookedTickets.add(record);
                System.out.printf("[Process %s] BOOKED: %s%n", processId, record);
            } else {
                System.out.printf("[Process %s] REJECTED: '%s' already booked — booking rejected.%n",
                        processId, currentTicketId);
            }
        }

        releaseCriticalSection();
    }

    private void releaseCriticalSection() throws RemoteException {
        List<String> toNotify;
        synchronized (this) {
            state = State.RELEASED;
            toNotify = new ArrayList<>(deferredQueue);
            deferredQueue.clear();
        }
        System.out.printf("[Process %s] *** RELEASING Critical Section | sending %d deferred replies ***%n%n",
                processId, toNotify.size());

        for (String id : toNotify) {
            System.out.printf("[Process %s] -> Deferred REPLY to Process %s%n", processId, id);
            peers.get(id).receiveReply(processId);
        }
    }

    // Priority for tie-breaking: A=3 (highest), B=2, C=1 (lowest)
    private int priority(String pid) {
        return switch (pid) {
            case "A" -> 3;
            case "B" -> 2;
            case "C" -> 1;
            default  -> 0;
        };
    }

    public String getProcessId() { return processId; }

    public synchronized List<String> getBookedTickets() {
        return new ArrayList<>(bookedTickets);
    }
}
