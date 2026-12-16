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
        var applied=new HashSet<String>();int balance=100;
        for(String id:List.of("pay-42","pay-42"))if(bad||applied.add(id))balance-=25;
        return ok("delivered=2 expectedBalance=75 actualBalance="+balance+" invariant="+(balance==75));
    }
}
