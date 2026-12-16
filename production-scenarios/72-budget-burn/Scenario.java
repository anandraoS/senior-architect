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
        int shortErrors=bad?120:3,longErrors=bad?900:50;
        double fast=shortErrors/10.0,slow=longErrors/100.0;
        return ok("SLO=99.9% shortRequests=10000 longRequests=100000 shortBurn="+fast+"x longBurn="+slow+"x");
    }
}
