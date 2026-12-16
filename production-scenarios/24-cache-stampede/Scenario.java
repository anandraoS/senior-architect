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
        var loads=new AtomicInteger();
        var values=new ConcurrentHashMap<String,Integer>();
        java.util.function.Function<String,Integer> load=k->{loads.incrementAndGet();cpu(15);return 42;};
        try(var pool=Executors.newFixedThreadPool(8)){
            var start=new CyclicBarrier(8);
            List<Callable<Integer>> jobs=new ArrayList<>();
            for(int i=0;i<8;i++)jobs.add(()->{
                Integer cached=values.get("hot");
                start.await(2,TimeUnit.SECONDS);
                if(!bad)return values.computeIfAbsent("hot",load);
                if(cached==null)values.put("hot",load.apply("hot"));
                return values.get("hot");
            });
            for(var future:pool.invokeAll(jobs,3,TimeUnit.SECONDS))future.get();
        }
        return ok("readers=8 originCalls="+loads.get());
    }
}
