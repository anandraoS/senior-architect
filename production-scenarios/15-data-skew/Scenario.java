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
        int size=bad&&n%4==0?350000:50;
        try(var c=db()){
            String v=sql(c,"select count(*) from generate_series(1,"+size+") as x where md5(x::text) like 'a%'");
            return ok("rowsExamined="+size+" matches="+v);
        }
    }
}
