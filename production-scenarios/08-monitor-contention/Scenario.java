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
        var gate=new Object();
        try(var pool=Executors.newFixedThreadPool(6)){
            List<Callable<Integer>> tasks=new ArrayList<>();
            for(int i=0;i<6;i++) tasks.add(()->{
                if(!bad) Thread.sleep(80);
                synchronized(gate){ if(bad) Thread.sleep(80); return 1; }
            });
            pool.invokeAll(tasks,2,TimeUnit.SECONDS);
        }
        return ok("six 80ms calls, lock scope="+(bad?"entire call":"update only"));
    }
}
