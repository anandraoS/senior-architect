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
    int retries;
    @Override Result exercise(boolean bad, int n) throws Exception {
        String[] records={"10",bad||retries>0?"bad":"11","12"};
        int delivered=0,quarantine=0;
        for(String s:records){
            try{Integer.parseInt(s);delivered++;}
            catch(NumberFormatException ex){
                if(bad)return error(503,"stuckOffset=1 retries="+(++retries)+" nextNotProcessed=true");
                quarantine++;retries=0;
            }
        }
        return ok("delivered="+delivered+" quarantined="+quarantine);
    }
}
