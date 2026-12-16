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
    Process worker;
    int launches;
    static class Worker {
        public static void main(String[] args) throws Exception {
            if (args[0].equals("invalid")) System.exit(23);
            while (System.in.read()!=-1) { }
        }
    }
    @Override Result exercise(boolean bad, int n) throws Exception {
        if (bad && worker!=null && worker.isAlive()) { worker.getOutputStream().close(); worker.waitFor(2,TimeUnit.SECONDS); }
        if (worker==null || !worker.isAlive()) {
            worker=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
                "-Xmx24m","-cp",System.getProperty("java.class.path"),"Scenario$Worker",bad?"invalid":"valid").start();
            launches++;
        }
        if(bad) {
            if(!worker.waitFor(2,TimeUnit.SECONDS)) worker.destroyForcibly();
            Thread.sleep(750);
            return error(503,"child="+worker.pid()+" exit="+(worker.isAlive()?"pending":worker.exitValue())+" launches="+launches);
        }
        return ok("healthy child="+worker.pid()+" launches="+launches);
    }
}
