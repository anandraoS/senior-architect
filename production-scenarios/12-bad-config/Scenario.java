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
        try {
            int timeout=Integer.parseInt(bad?"500ms":"500");
            return ok("validated timeoutMs="+timeout);
        } catch(NumberFormatException e){return error(503,"revision=B key=timeoutMs error=NumberFormatException");}
    }
}
