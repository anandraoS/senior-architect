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
        var units=new AtomicInteger(1);var gate=new CyclicBarrier(2);
        Callable<Boolean> reserve=()->{boolean available=units.get()>0;gate.await(2,TimeUnit.SECONDS);if(!bad)return units.compareAndSet(1,0);if(available)units.decrementAndGet();return available;};
        int confirmed=0;
        try(var pool=Executors.newFixedThreadPool(2)){for(var f:pool.invokeAll(List.of(reserve,reserve)))if(f.get())confirmed++;}
        return ok("initial=1 confirmed="+confirmed+" remaining="+units.get());
    }
}
