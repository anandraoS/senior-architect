import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Locale;

public final class CacheShell {
    private static final String HELP =
        "SET key value [PX milliseconds] | GET key | DEL key | PTTL key | INCR key | SIZE | QUIT";

    static String execute(CustomCache cache, String line) {
        String[] args = line.strip().split("\\s+");
        String op = args[0].toUpperCase(Locale.ROOT);
        if (op.equals("SET")) {
            if (args.length == 3) cache.set(args[1], args[2]);
            else if (args.length == 5 && args[3].equalsIgnoreCase("PX"))
                cache.set(args[1], args[2], Long.parseLong(args[4]));
            else throw new IllegalArgumentException(HELP);
            return "OK";
        }
        if (op.equals("SIZE") && args.length == 1) return Integer.toString(cache.size());
        if (args.length != 2) throw new IllegalArgumentException(HELP);
        String key = args[1];
        return switch (op) {
            case "GET" -> {
                String result = cache.get(key);
                yield result == null ? "(nil)" : result;
            }
            case "DEL" -> cache.delete(key) ? "1" : "0";
            case "INCR" -> Long.toString(cache.increment(key));
            case "PTTL" -> Long.toString(cache.pttl(key));
            default -> throw new IllegalArgumentException(HELP);
        };
    }

    public static void main(String[] args) throws Exception {
        int capacity;
        try {
            capacity = args.length == 0 ? 3 : Integer.parseInt(args[0]);
            if (args.length > 1 || capacity < 1) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            System.err.println("Cache capacity must be one integer from 1 to 2147483647.");
            System.exit(2);
            return;
        }
        var cache = new CustomCache(capacity);
        var reader = new BufferedReader(new InputStreamReader(System.in));
        System.out.println("Local cache, capacity " + capacity + " entries");
        System.out.println(HELP);
        while (true) {
            if (System.console() != null) System.out.print("> ");
            String line = reader.readLine();
            if (line == null || line.strip().equalsIgnoreCase("QUIT")) return;
            if (line.isBlank()) continue;
            try {
                System.out.println(execute(cache, line));
            } catch (IllegalArgumentException | ArithmeticException ex) {
                System.out.println("ERR " + ex.getMessage());
            }
        }
    }
}
