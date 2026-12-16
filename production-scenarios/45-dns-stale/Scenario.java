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
        int age=n%2==0?90:5;
        String target=bad&&age>60?"old":"new";
        String e="resolverAgeSeconds="+age+" target="+target;
        return target.equals("old")?error(502,e):ok(e);
    }
}
