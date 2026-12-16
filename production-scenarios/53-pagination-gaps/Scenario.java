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
        var ids=new ArrayList<>(List.of(4,3,2,1));var result=new ArrayList<>(ids.subList(0,2));
        ids.add(0,5);
        if(bad)result.addAll(ids.subList(2,4));else result.addAll(ids.stream().filter(i->i<3).toList());
        return ok("original=[4,3,2,1] exported="+result);
    }
}
