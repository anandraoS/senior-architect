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
        int committed=bad?1:0;boolean sent=false;
        if(committed==0){sent=true;committed=1;}
        return ok("simulatedRestart=true lag="+(1-committed)+" receipt="+sent);
    }
}
