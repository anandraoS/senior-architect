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
        int desired=8,slots=bad?3:10,ready=Math.min(desired,slots);
        String e="desired=8 scheduled="+ready+" pending="+(desired-ready)+" queueGrowth="+Math.max(0,700-ready*100);
        return ready<desired?error(503,e):ok(e);
    }
}
