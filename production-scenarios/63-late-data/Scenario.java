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
        int watermark=100,allowedDelay=bad?0:15;
        var ids=new HashSet<Integer>();
        for(int t:List.of(102,92,92,104))if(t>=watermark-allowedDelay)ids.add(t);
        return ok("uniqueExpected=3 included="+ids.size()+" lateOrderIncluded="+ids.contains(92));
    }
}
