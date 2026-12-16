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
        try(var c=db()){
            long t=System.nanoTime();
            sql(c,bad?"select pg_sleep(0.65)":"select pg_sleep(0.005)");
            return ok("statementMs="+(System.nanoTime()-t)/1000000+" connection established before timer");
        }
    }
}
