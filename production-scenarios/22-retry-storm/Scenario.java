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
        int calls=0;
        for(int gateway=0;gateway<3;gateway++){
            for(int client=0;client<3;client++){
                calls++;Thread.sleep(35);
                if(!bad)return ok("customerRequests=1 attempts="+calls);
            }
        }
        return error(503,"customerRequests=1 attempts="+calls+" layers=2");
    }
}
