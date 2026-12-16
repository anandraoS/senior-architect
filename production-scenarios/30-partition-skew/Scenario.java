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
        int[] counts=new int[6];
        for(int i=0;i<120;i++)counts[(bad&&i<100)?0:i%6]++;
        return ok("partitionLoad="+Arrays.toString(counts)+" busiest="+Arrays.stream(counts).max().orElseThrow());
    }
}
