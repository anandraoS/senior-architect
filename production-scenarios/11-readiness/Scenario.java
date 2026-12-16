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
        var ready=CompletableFuture.completedFuture(!bad);
        return ready.get()?ok("liveness=UP readiness=UP routed=true"):error(503,"liveness=UP readiness=DOWN requiredCatalog=false routed=false");
    }
}
