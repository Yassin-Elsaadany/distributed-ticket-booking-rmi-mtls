import java.util.HashSet;
import java.util.Set;

// Shared central database — simulates the single resource all processes compete to access.
public class BookingDatabase {
    private static final Set<String> booked = new HashSet<>();

    // Returns true if booking succeeded, false if ticket was already taken.
    public static synchronized boolean book(String ticketId) {
        if (booked.contains(ticketId)) {
            return false;
        }
        booked.add(ticketId);
        return true;
    }
}
