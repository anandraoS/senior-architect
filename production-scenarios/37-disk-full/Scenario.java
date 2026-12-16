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
        int capacity=1024,used=bad?1000:320,write=64;
        String e="availableKiB="+(capacity-used)+" requestedKiB="+write;
        return used+write>capacity?error(507,e):ok(e);
    }
}
