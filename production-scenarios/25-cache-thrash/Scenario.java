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
    LinkedHashMap<Integer,Integer> cache=new LinkedHashMap<>(32,0.75f,true);
    @Override Result exercise(boolean bad, int n) throws Exception {
        int capacity=bad?4:16,misses=0,evicted=0;
        for(int i=0;i<12;i++){
            if(cache.get(i)==null){misses++;Thread.sleep(20);cache.put(i,i);}
            while(cache.size()>capacity){cache.remove(cache.keySet().iterator().next());evicted++;}
        }
        return ok("keys=12 capacity="+capacity+" misses="+misses+" evictions="+evicted);
    }
}
