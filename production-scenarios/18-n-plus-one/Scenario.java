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
        try(var c=db()){
            int total=0;
            if(bad){for(int i=1;i<=40;i++)total+=Integer.parseInt(sql(c,"select "+i));}
            else total=Integer.parseInt(sql(c,"select sum(x) from generate_series(1,40) x"));
            return ok("roundTrips="+(bad?40:1)+" sum="+total);
        }
    }
}
