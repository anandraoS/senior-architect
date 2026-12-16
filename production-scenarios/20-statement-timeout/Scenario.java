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
        try(var c=db()){
            c.setAutoCommit(false);
            try{
                sql(c,"set local statement_timeout='300ms'");
                sql(c,bad?"select pg_sleep(0.8)":"select pg_sleep(0.01)");
                return ok("statement within 300ms");
            }catch(SQLException ex){
                if(!"57014".equals(ex.getSQLState()))throw ex;
                return error(504,"SQLState=57014 statement cancelled");
            }finally{c.rollback();}
        }
    }
}
