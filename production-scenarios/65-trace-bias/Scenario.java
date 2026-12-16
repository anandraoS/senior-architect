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
        int errors=0,kept=0;
        for(int i=1;i<=100;i++)if(i%10==1){errors++;if(!bad||i%10==0)kept++;}
        return ok("requests=100 ingressErrors="+errors+" retainedErrorTraces="+kept);
    }
}
