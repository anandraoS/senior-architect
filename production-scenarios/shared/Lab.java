import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.lang.management.*;
import java.net.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Single-user incident rehearsal. The browser is read-only. */
abstract class Lab {
    record Result(int status, String evidence) {}
    static Result ok(String detail) { return new Result(200, detail); }
    static Result error(int code, String detail) { return new Result(code, detail); }
    abstract Result exercise(boolean incident, int sequence) throws Exception;
    static volatile long sink;
    static void cpu(int millis) {
        long until = System.nanoTime() + millis * 1_000_000L, v = 1;
        while (System.nanoTime() < until) v = v * 1664525 + 1013904223;
        sink = v;
    }
    static int burst(int requests, int workers, int workMs, int deadlineMs) throws Exception {
        var pool = Executors.newFixedThreadPool(workers);
        try {
            List<Callable<Integer>> jobs = new ArrayList<>();
            for (int i=0; i<requests; i++) jobs.add(() -> { Thread.sleep(workMs); return 1; });
            return (int)pool.invokeAll(jobs, deadlineMs, TimeUnit.MILLISECONDS)
                    .stream().filter(Future::isCancelled).count();
        } finally { pool.shutdownNow(); }
    }
    static Connection db() throws Exception {
        String password = Files.readString(Path.of("../week-02/.run/db-app-password")).trim();
        return DriverManager.getConnection("jdbc:postgresql://127.0.0.1:20202/phonerush?connectTimeout=3&socketTimeout=5&ApplicationName=incident-lab",
                "phonerush_app", password);
    }
    static String sql(Connection c, String query) throws SQLException {
        try (var s=c.createStatement()) {
            s.setQueryTimeout(3);
            if (!s.execute(query)) return "updated";
            try (var r=s.getResultSet()) { return r.next() ? r.getString(1) : "empty"; }
        }
    }
    static final List<String> rows = new CopyOnWriteArrayList<>();
    static volatile String phase = "ready";
    static String name;
    static Path output;
    static long pid = ProcessHandle.current().pid();
    static void serve() throws Exception {
        var web = HttpServer.create(new InetSocketAddress("127.0.0.1",20990),8);
        byte[] html=Files.readString(Path.of("shared/dashboard.html"))
                .replace("/* INLINE_FAULTS */", Files.readString(Path.of("shared/faults.js"))).getBytes(UTF_8);
        web.createContext("/", x -> {
            String path=x.getRequestURI().getPath();
            if (!"GET".equals(x.getRequestMethod()) || !(path.equals("/") || path.equals("/samples"))) {
                x.sendResponseHeaders(404,-1); x.close(); return;
            }
            boolean page=path.equals("/");
            byte[] bytes=page ? html : (name+"\t"+phase+"\t"+pid+"\n"+String.join("\n",rows)).getBytes(UTF_8);
            x.getResponseHeaders().set("Content-Type",page?"text/html; charset=utf-8":"text/plain; charset=utf-8");
            x.getResponseHeaders().set("Cache-Control","no-store");
            x.sendResponseHeaders(200,bytes.length);
            try (var stream=x.getResponseBody()) { stream.write(bytes); }
        });
        web.start();
    }
    static void phase(Lab project,String label,int seconds) throws Exception {
        phase=label;
        var os=(com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
        long stop=System.nanoTime()+seconds*1_000_000_000L;
        int n=0;
        while(System.nanoTime()<stop) {
            long start=System.nanoTime(), cpuStart=os.getProcessCpuTime();
            Result result=project.exercise(label.equals("incident"),++n);
            long elapsed=Math.max(1,System.nanoTime()-start);
            long cpu=Math.max(0,os.getProcessCpuTime()-cpuStart);
            long heap=ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed()/1048576;
            String row=String.join("\t",Instant.now().toString(),label,""+n,""+result.status(),
                    ""+TimeUnit.NANOSECONDS.toMillis(elapsed),""+Math.round(cpu*100.0/elapsed),""+heap,
                    ""+ManagementFactory.getThreadMXBean().getThreadCount(),result.evidence().replaceAll("[\\r\\n\\t]"," "));
            rows.add(row);
            Files.writeString(output.resolve("samples.tsv"),row+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
            System.out.println(row);
            Thread.sleep(100);
        }
    }
    public static void main(String[] args) throws Exception {
        name=args[0]; output=Path.of(args[1]);
        var project=new Scenario();
        boolean batch = args.length == 3 && args[2].equals("--batch");
        if (!batch) serve();
        Files.writeString(output.resolve("pid"),pid+"\n");
        Files.writeString(output.resolve("samples.tsv"),"utc\tphase\tprobe\tstatus\tms\tcpuPctOneCore\theapMiB\tthreads\tevidence\n");
        try {
            System.out.println("PID "+pid+" | 8s baseline, 35s incident, 12s recovery");
            phase(project,"baseline",8);
            phase(project,"incident",35);
            phase(project,"recovery",12);
            phase="finished";
            if (batch) System.exit(0);
            System.out.println("Complete. Dashboard available for 5 minutes.");
            Thread.sleep(300000);
        } catch(Exception ex) {
            phase="aborted";
            System.err.println("Lab error: "+ex.getClass().getSimpleName()+
                    (ex instanceof SQLException s ? " SQLState="+s.getSQLState() : ""));
            System.exit(1);
        }
        System.exit(0);
    }
}
