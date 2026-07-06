public class LamportClock {
    private int time = 0;

    public synchronized int tick() {
        return ++time;
    }

    // Call on receive: clock = max(local, received) + 1
    public synchronized int update(int received) {
        time = Math.max(time, received) + 1;
        return time;
    }

    public synchronized int get() {
        return time;
    }
}
