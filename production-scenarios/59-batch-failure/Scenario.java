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
        int posted=0,rejected=0;
        for(int amount:List.of(10,15,-1,25)){if(amount<0){rejected++;if(bad){posted=0;break;}}else posted++;}
        return ok("independentItems=4 posted="+posted+" invalid="+rejected+" unresolved="+(4-posted-rejected));
    }
}
