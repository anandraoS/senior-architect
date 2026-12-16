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
        try(var pool=Executors.newFixedThreadPool(2);var priority=Executors.newSingleThreadExecutor()){
            for(int i=0;i<8;i++)pool.submit(()->{Thread.sleep(100);return 1;});
            var request=(bad?pool:priority).submit(()->{Thread.sleep(5);return 1;});
            try{request.get(120,TimeUnit.MILLISECONDS);return ok("interactive completed under 120ms");}
            catch(TimeoutException ex){return error(503,"interactive queued behind batch, budget=120ms");}
            finally{pool.shutdownNow();}
        }
    }
}
