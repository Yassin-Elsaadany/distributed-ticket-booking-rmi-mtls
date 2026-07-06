# Distributed Ticket Booking System — Java RMI + Ricart-Agrawala + mTLS

A distributed systems security project that simulates **three ticket-booking processes** coordinating access to a shared ticket database. The system implements the **Ricart-Agrawala distributed mutual exclusion algorithm**, uses **Lamport logical clocks** for request ordering, and protects inter-process communication with **Mutual TLS (mTLS)** over Java RMI.

## Highlights

- Java RMI distributed architecture with three processes: A, B, and C
- Ricart-Agrawala mutual exclusion with `RELEASED`, `WANTED`, and `HELD` states
- Lamport logical clocks for distributed request ordering
- Tie-breaking rule for equal timestamps: `A > B > C`
- Shared booking database simulation to prevent double-booking
- Mutual TLS using `SslRMIClientSocketFactory` and `SslRMIServerSocketFactory`
- Demo scenario where Process A and Process B request `TICKET-007` at the same time

## Project Structure

```text
src/
  BookingDatabase.java   Shared synchronized ticket database simulation
  BookingServer.java     Ricart-Agrawala state machine + RMI service implementation
  BookingService.java    Remote interface for REQUEST and REPLY messages
  LamportClock.java      Thread-safe Lamport logical clock
  Main.java              Demo bootstrap: processes, registries, mTLS, scenario
scripts/
  generate-certs.sh      Generates local demo mTLS keystore/truststore
docs/
  Technical_Report_Distributed_Ticket_Booking_System.pdf
```

## How It Works

1. A process wanting to book a ticket changes state from `RELEASED` to `WANTED`.
2. It increments its Lamport clock and sends a `REQUEST <timestamp, processId>` to all peers.
3. Each peer replies immediately, defers, or applies timestamp/priority comparison.
4. The requester enters the critical section only after receiving all replies.
5. The ticket is written to the shared database inside the critical section.
6. Deferred replies are sent after leaving the critical section.

## Security Design

The system secures Java RMI communication with Mutual TLS. This protects request/reply messages from interception or timestamp tampering and requires both sides to present a trusted certificate during communication.

## Run Locally

Requirements:

- JDK 17+
- Bash shell for the helper script

```bash
git clone https://github.com/Yassin-Elsaadany/distributed-ticket-booking-rmi-mtls.git
cd distributed-ticket-booking-rmi-mtls
./run.sh
```

The first run generates demo TLS certificates in `certs/`, compiles the Java files, and runs the concurrent booking scenario.

## Expected Result

Process A and Process B request the same ticket concurrently. Because both requests can have the same Lamport timestamp, the tie-breaking rule gives Process A priority. Process A books the ticket first, and Process B later enters the critical section but rejects the duplicate booking.

## Notes

- The generated certificate is for local demonstration only.
- The `certs/` directory is ignored by Git.
- Do not upload real private keys, keystores, passwords, or production credentials.

## Author

Yassin Elsaadany
