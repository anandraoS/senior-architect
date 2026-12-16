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
    List<byte[]> cache=new ArrayList<>();
    @Override Result exercise(boolean bad, int n) throws Exception {
        if(!bad) cache.clear();
        else if(cache.size()<64) cache.add(new byte[1024*1024]);
        Thread.sleep(200);
        return ok("retainedMiB="+cache.size()+" safetyCapMiB=64");
    }
}
