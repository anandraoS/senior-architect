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
    Queue<Integer> queue=new ArrayDeque<>();
    int id;
    @Override Result exercise(boolean bad, int n) throws Exception {
        for(int i=0;i<12;i++)queue.add(++id);
        int count=0;
        while(count<(bad?5:48)&&!queue.isEmpty()){queue.remove();count++;}
        return ok("arrived=12 processed="+count+" outstanding="+queue.size()+" workers="+(bad?1:6));
    }
}
