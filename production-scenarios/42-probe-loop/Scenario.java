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
        int init=bad?75:15,interval=10,failures=3;
        String e="initSeconds="+init+" probeBudgetSeconds="+interval*failures;
        return init>interval*failures?error(503,e+" killedBeforeReady=true"):ok(e);
    }
}
