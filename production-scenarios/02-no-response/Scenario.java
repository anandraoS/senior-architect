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
        var signal=new CountDownLatch(bad?1:0);
        boolean ready=signal.await(1200,TimeUnit.MILLISECONDS);
        return ready?ok("heartbeat=UP callback=received"):error(504,"heartbeat=UP callback=missing deadlineMs=1200");
    }
}
