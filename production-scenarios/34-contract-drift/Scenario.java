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
        boolean canary=bad&&n%4==0;
        Map<String,Integer> body=canary?Map.of("amountMinor",1200):Map.of("amountMinor",1200,"amount",1200);
        return body.containsKey("amount")?ok("oldClient=pass newClient=pass"):error(502,"canary v2 missing field=amount oldClient=failed");
    }
}
