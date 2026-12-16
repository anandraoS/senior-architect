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
        var a=new ReentrantLock();var b=new ReentrantLock();
        var barrier=new CyclicBarrier(2);
        try(var pool=Executors.newFixedThreadPool(2)){
            var one=pool.submit(()->pair(a,b,bad,barrier));
            var two=pool.submit(()->pair(bad?b:a,bad?a:b,bad,barrier));
            boolean x=one.get(2,TimeUnit.SECONDS),y=two.get(2,TimeUnit.SECONDS);
            return x&&y?ok("both completed A then B"):error(409,"opposite lock order timed out A/B="+x+" B/A="+y);
        }
    }
    boolean pair(ReentrantLock a, ReentrantLock b, boolean bad,CyclicBarrier barrier) throws Exception {
        a.lockInterruptibly();
        try {
            if(bad)barrier.await(1,TimeUnit.SECONDS);
            if(!b.tryLock(300,TimeUnit.MILLISECONDS))return false;
            b.unlock(); return true;
        } finally {a.unlock();}
    }
}
