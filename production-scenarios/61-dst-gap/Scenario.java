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
        var local=LocalDateTime.of(2026,3,8,2,30);
        var zone=ZoneId.of("America/New_York");
        boolean gap=zone.getRules().getValidOffsets(local).isEmpty();
        return ok("requested="+local+" gap="+gap+" run="+(gap&&bad?"skipped":local.atZone(zone)));
    }
}
