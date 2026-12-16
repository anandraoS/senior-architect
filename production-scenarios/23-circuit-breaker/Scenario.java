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
    int consecutive;
    long reopen;
    @Override Result exercise(boolean bad, int n) throws Exception {
        if(System.nanoTime()<reopen)return error(503,"breaker=OPEN outboundCalls=0");
        boolean probe=consecutive>=3;
        Thread.sleep(bad?250:10);
        if(bad){
            if(++consecutive>=3)reopen=System.nanoTime()+TimeUnit.SECONDS.toNanos(2);
            return error(504,"outboundCalls=1 failures="+consecutive);
        }
        consecutive=0;reopen=0;
        return ok(probe?"HALF_OPEN probe accepted":"breaker=CLOSED");
    }
}
