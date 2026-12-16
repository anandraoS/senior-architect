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
        int heap=96,nativeMiB=bad?180:40,limit=256;
        String e="heapMiB="+heap+" nativeMiB="+nativeMiB+" budgetMiB="+limit;
        return heap+nativeMiB>limit?error(503,e+" modeledExit=137"):ok(e);
    }
}
