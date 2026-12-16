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
        var claims=new HashSet<String>();
        for(String worker:List.of("east","west"))claims.add("period-42"+(bad?worker:""));
        return ok("workers=2 acceptedFiles="+claims.size());
    }
}
