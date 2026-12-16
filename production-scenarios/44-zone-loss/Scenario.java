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
        int zone=n%3;boolean down=bad&&zone==1;
        String e="zone="+zone+" paymentEndpoint="+(down?"unavailable":"ready");
        return down?error(503,e):ok(e);
    }
}
