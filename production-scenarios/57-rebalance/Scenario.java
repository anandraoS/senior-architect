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
        int records=bad?500:50,ms=records*800;
        String e="batch="+records+" estimatedPollGapMs="+ms+" maxPollMs=300000";
        return ms>300000?error(503,e+" assignmentLost=true"):ok(e);
    }
}
