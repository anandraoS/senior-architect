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
        int size=new int[]{511,512,513}[n%3],limit=bad?512:1024;
        String e="payloadKiB="+size+" limitKiB="+limit;
        return size>limit?error(413,e+" backendCalls=0"):ok(e+" backendCalls=1");
    }
}
