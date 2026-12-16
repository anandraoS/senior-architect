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
    List<InputStream> open=new ArrayList<>();
    @Override Result exercise(boolean bad, int n) throws Exception {
        if(!bad){for(var s:open)s.close();open.clear();}
        if(open.size()>=24)return error(503,"private handle budget exhausted open="+open.size());
        var stream=Files.newInputStream(Path.of("shared/dashboard.html"));
        if(bad)open.add(stream);else stream.close();
        return ok("openLabHandles="+open.size()+" cap=24");
    }
}
