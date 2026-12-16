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
        long t=System.nanoTime();
        Thread.sleep(bad?680:12);
        long quote=(System.nanoTime()-t)/1000000;
        Thread.sleep(8);
        return ok("shippingQuoteMs="+quote+" localWorkMs=8");
    }
}
