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
        int ready=bad?4:6,demand=450,miss=Math.max(0,demand-ready*100);
        String e="requestsPerSecond=450 ready="+ready+" rejectedPerSecond="+miss;
        return miss>0?error(503,e):ok(e);
    }
}
