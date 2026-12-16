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
        var series=new HashSet<String>();
        for(int i=0;i<500;i++)series.add("/orders/"+(bad?String.valueOf(i):"{id}"));
        return ok("series="+series.size()+" budget=100 rejected="+Math.max(0,series.size()-100));
    }
}
