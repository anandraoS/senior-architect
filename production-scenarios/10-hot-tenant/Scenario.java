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
        boolean heavy=n%5==0;
        cpu(bad&&heavy?460:6);
        return ok("cohort="+(heavy?"bulk-export":"interactive")+" rankWork="+sink);
    }
}
