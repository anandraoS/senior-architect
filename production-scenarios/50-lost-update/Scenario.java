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
        var balance=new AtomicInteger(100);
        var gate=new CyclicBarrier(2);
        Callable<Integer> credit=()->{int old=balance.get();gate.await(2,TimeUnit.SECONDS);if(bad)balance.set(old+10);else balance.addAndGet(10);return 1;};
        try(var pool=Executors.newFixedThreadPool(2)){for(var f:pool.invokeAll(List.of(credit,credit)))f.get();}
        return ok("two credits expected=120 actual="+balance.get());
    }
}
