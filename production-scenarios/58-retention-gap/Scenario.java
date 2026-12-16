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
        int next=120,earliest=bad?200:100;
        int missing=Math.max(0,earliest-next);
        return missing>0?error(409,"next=120 earliest=200 missing="+missing):ok("next=120 earliest=100 gap=0");
    }
}
