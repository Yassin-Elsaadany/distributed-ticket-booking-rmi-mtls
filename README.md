# Distributed Ticket Booking System — Java RMI + Ricart-Agrawala + mTLS

![Java](https://img.shields.io/badge/Java-17-orange)
![RMI](https://img.shields.io/badge/Java-RMI-blue)
![Security](https://img.shields.io/badge/Security-mTLS-green)
![Distributed Systems](https://img.shields.io/badge/Distributed%20Systems-Ricart--Agrawala-purple)

A distributed systems security project that simulates three ticket-booking processes coordinating access to a shared ticket database.

The system implements the Ricart-Agrawala distributed mutual exclusion algorithm, uses Lamport logical clocks for request ordering, and secures inter-process communication with Mutual TLS over Java RMI.

---

## Highlights

- Java RMI distributed architecture with three processes: A, B, and C
- Ricart-Agrawala mutual exclusion algorithm
- Process states: RELEASED, WANTED, and HELD
- Lamport logical clocks for distributed request ordering
- Tie-breaking rule for equal timestamps: A > B > C
- Shared booking database simulation to prevent double-booking
- Mutual TLS using Java SSL RMI socket factories
- Demo scenario where Process A and Process B request TICKET-007 at the same time

---

## Project Structure

- src/BookingDatabase.java — Shared synchronized ticket database simulation
- src/BookingServer.java — Ricart-Agrawala state machine and RMI service implementation
- src/BookingService.java — Remote interface for REQUEST and REPLY messages
- src/LamportClock.java — Thread-safe Lamport logical clock
- src/Main.java — Demo bootstrap for processes, registries, mTLS, and scenario
- scripts/generate-certs.sh — Generates local demo mTLS keystore and truststore
- docs/Technical_Report_Distributed_Ticket_Booking_System.pdf — Full technical report

---

## How It Works

1. A process wanting to book a ticket changes state from RELEASED to WANTED.
2. It increments its Lamport clock and sends a REQUEST message with timestamp and process ID to all peers.
3. Each peer replies immediately, defers the reply, or compares timestamp and priority.
4. The requester enters the critical section only after receiving all required replies.
5. The ticket is written to the shared database inside the critical section.
6. Deferred replies are sent after leaving the critical section.

---

## Security Design

The system secures Java RMI communication using Mutual TLS.

This helps protect request and reply messages from interception or tampering during communication. Both sides must present trusted certificates before communication is accepted.

---

## Run Locally

Requirements:

- JDK 17 or newer
- Bash shell for the helper script

Commands:

git clone https://github.com/Yassin-Elsaadany/distributed-ticket-booking-rmi-mtls.git

cd distributed-ticket-booking-rmi-mtls

./run.sh

The first run generates demo TLS certificates in the certs/ directory, compiles the Java files, and runs the concurrent booking scenario.

---

## Expected Result

Process A and Process B request the same ticket at the same time.

Because both requests can have the same Lamport timestamp, the tie-breaking rule gives Process A priority. Process A books the ticket first, then Process B later enters the critical section but rejects the duplicate booking.

---

## Important Notes

- The generated certificate is for local demonstration only.
- The certs/ directory is ignored by Git.
- Do not upload real private keys, keystores, passwords, or production credentials.
- This project is for educational and portfolio purposes.

---

## Skills Demonstrated

- Distributed systems concepts
- Java RMI
- Ricart-Agrawala mutual exclusion
- Lamport logical clocks
- Mutual TLS
- Secure communication between distributed processes
- Concurrency and synchronization
- Technical documentation

---

## CV Description

**Distributed Ticket Booking System — Java RMI with Mutual TLS** — Built a distributed ticket booking system using Java RMI. Implemented Ricart-Agrawala mutual exclusion, Lamport logical clocks, and Mutual TLS to secure communication between distributed processes and prevent double-booking.

---

## Author

**Yassin Elsaadany**

GitHub: [Yassin-Elsaadany](https://github.com/Yassin-Elsaadany)
