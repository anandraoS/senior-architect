import java.util.NoSuchElementException;
import java.util.Objects;

/** Smooth weighted round robin over a small set of named destinations. */
public final class CustomLoadBalancer {
    private static final class Server {
        final String name;
        final int weight;
        long score;
        boolean healthy = true;
        Server(String name, int weight) { this.name = name; this.weight = weight; }
    }
    private final CustomArrayList<Server> servers = new CustomArrayList<>();

    private Server find(String name) {
        for (int i = 0; i < servers.size(); i++)
            if (servers.get(i).name.equals(name)) return servers.get(i);
        return null;
    }

    public synchronized void add(String name, int weight) {
        if (Objects.requireNonNull(name).isBlank() || weight < 1 || find(name) != null)
            throw new IllegalArgumentException("Expected a unique destination and positive weight");
        servers.add(new Server(name, weight));
        resetScores();
    }

    private void resetScores() {
        for (int i = 0; i < servers.size(); i++) servers.get(i).score = 0;
    }

    public synchronized void healthy(String name, boolean value) {
        Server server = find(name);
        if (server == null) throw new NoSuchElementException();
        if (server.healthy != value) {
            server.healthy = value;
            resetScores();
        }
    }

    public synchronized String next() {
        Server best = null;
        long total = 0;
        for (int i = 0; i < servers.size(); i++) {
            Server s = servers.get(i);
            if (!s.healthy) continue;
            s.score += s.weight;
            total += s.weight;
            if (best == null || s.score > best.score) best = s;
        }
        if (best == null) throw new NoSuchElementException("No healthy destination");
        best.score -= total;
        return best.name;
    }
}
