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
        int misses=burst(2,bad?1:2,220,350);
        return misses==0?ok("independent work within 350ms"):error(504,"two serial 220ms steps exceeded 350ms");
    }
}
