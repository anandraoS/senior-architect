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
        int missed=burst(24,4,bad?180:5,350);
        String msg="workers=4 submitted=24 deadlineMisses="+missed;
        return missed>0?error(503,msg):ok(msg);
    }
}
