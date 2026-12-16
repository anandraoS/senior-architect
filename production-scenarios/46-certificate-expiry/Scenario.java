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
        Instant now=Instant.now(),expiry=now.plusSeconds(bad&&n%2==0?-60:86400);
        String e="listener="+n%2+" validForSeconds="+Duration.between(now,expiry).toSeconds();
        return expiry.isBefore(now)?error(502,e):ok(e);
    }
}
