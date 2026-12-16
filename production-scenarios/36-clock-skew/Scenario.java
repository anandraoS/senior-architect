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
        Instant now=Instant.now();
        boolean affected=bad&&n%3==0;
        Clock replica=Clock.offset(Clock.fixed(now,ZoneOffset.UTC),Duration.ofSeconds(affected?180:0));
        return replica.instant().isAfter(now.plusSeconds(60))?error(401,"node=B skewSeconds=180 expired=true"):ok("clock aligned validity=60s");
    }
}
