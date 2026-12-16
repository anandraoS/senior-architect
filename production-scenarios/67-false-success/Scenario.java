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
        boolean declined=n%4==0;
        String detail="committed="+!declined+" businessAlert="+(declined&&!bad);
        return declined&&!bad?error(503,detail):ok(detail);
    }
}
