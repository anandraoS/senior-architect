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
        int pause=bad?80:0;
        for(int i=0;i<4;i++){cpu(20);Thread.sleep(pause);}
        return ok("computeBudgetMs=80 modeledThrottleMs="+4*pause);
    }
}
