import java.rmi.Remote;
import java.rmi.RemoteException;

public interface BookingService extends Remote {
    void receiveRequest(int timestamp, String processId, String ticketId) throws RemoteException;
    void receiveReply(String fromProcessId) throws RemoteException;
}
