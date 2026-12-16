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
        int misses=burst(10,2,bad?200:5,350);
        String evidence="pool=2 borrowers=10 acquisitionOrWorkTimeouts="+misses+" SQL budget=5ms";
        return misses==0?ok(evidence):error(503,evidence);
    }
}
