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
        try(var owner=db();var waiter=db()){
            owner.setAutoCommit(false);waiter.setAutoCommit(false);
            try {
                int key=Integer.parseInt(sql(owner,"select pg_backend_pid()"));
                if(bad)sql(owner,"select pg_advisory_xact_lock(20990,"+key+")");
                sql(waiter,"set local lock_timeout='700ms'");
                sql(waiter,"select pg_advisory_xact_lock(20990,"+key+")");
                return ok("lock acquired immediately");
            } catch(SQLException e){
                if(!"55P03".equals(e.getSQLState()))throw e;
                return error(503,"SQLState=55P03 lock_timeout=700ms");
            } finally {owner.rollback();waiter.rollback();}
        }
    }
}
