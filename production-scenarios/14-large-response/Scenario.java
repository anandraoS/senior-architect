import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.*;
import java.lang.management.ManagementFactory;

final class Scenario extends Lab {
    @Override Result exercise(boolean bad, int n) throws Exception {
        int records=bad&&n%3==0?8000:50;
        byte[] body="{\"order\":123,\"currency\":\"INR\"}\n".repeat(records).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Thread.sleep(body.length/400);
        return ok("rows="+records+" bytes="+body.length+" modeledLink=400B/ms");
    }
}
