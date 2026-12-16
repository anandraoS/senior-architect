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
        int critical=80,background=bad?60:15,limit=100;
        int rejected=Math.max(0,critical+background-limit);
        String e="critical=80 background="+background+" capacity=100 rejected="+rejected;
        return rejected>0?error(503,e):ok(e);
    }
}
