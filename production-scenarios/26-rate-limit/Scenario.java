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
    long window=-1;
    int used;
    @Override Result exercise(boolean bad, int n) throws Exception {
        long now=System.nanoTime()/1000000000;
        if(window!=now){window=now;used=0;}
        if(!bad)Thread.sleep(190);
        if(++used>5)return error(429,"tenant=batch limit=5/s retryAfter=1s");
        return ok("batch accepted in window="+used);
    }
}
