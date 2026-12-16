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
        var orders=new HashSet<Integer>();var outbox=new HashSet<Integer>();var delivered=new HashSet<Integer>();
        orders.add(n);if(!bad)outbox.add(n);
        boolean interrupted=n%3==0;
        if(!interrupted)delivered.add(n);
        delivered.addAll(outbox);
        return ok("order="+n+" sendInterrupted="+interrupted+" missing="+!delivered.containsAll(orders));
    }
}
