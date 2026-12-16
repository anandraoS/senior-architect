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
        int stock=10;stock--;boolean rejected=true;
        var releases=new HashSet<Integer>();
        for(int retry=0;retry<2;retry++)if(rejected&&!bad&&releases.add(n))stock++;
        return ok("payment=rejected opening=10 available="+stock+" releases="+releases.size());
    }
}
