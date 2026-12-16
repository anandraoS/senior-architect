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
    volatile byte[] scratch;
    @Override Result exercise(boolean bad, int n) throws Exception {
        int blocks=bad?128:2;
        for(int i=0;i<blocks;i++){scratch=new byte[128*1024];scratch[0]=(byte)i;}
        long gc=ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b->b.getCollectionCount()).sum();
        return ok("allocatedKiB="+blocks*128+" collectionsSinceStart="+gc);
    }
}
