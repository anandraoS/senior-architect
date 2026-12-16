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
        var fee=new java.math.BigDecimal("0.005");var mode=java.math.RoundingMode.HALF_UP;
        var total=bad?fee.setScale(2,mode).multiply(java.math.BigDecimal.TEN):fee.multiply(java.math.BigDecimal.TEN).setScale(2,mode);
        return ok("lines=10 policy=round-total expected=0.05 charged="+total);
    }
}
