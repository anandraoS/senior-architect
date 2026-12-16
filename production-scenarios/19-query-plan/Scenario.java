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
            String table="phonerush.lab_plan_"+UUID.randomUUID().toString().replace("-","");
            try{
                sql(c,"create table "+table+"(id int primary key)");
                sql(c,"insert into "+table+" select generate_series(1,20000)");
                sql(c,"analyze "+table);
                String q="explain (analyze,buffers) select id from "+table+" where "+(bad?"id::text='19888'":"id=19888");
                long t=System.nanoTime();
                String plan=sql(c,q);
                return ok("planAndExecutionUs="+(System.nanoTime()-t)/1000+" "+plan.replace(table.substring(table.indexOf('.')+1),"fixture"));
            }finally{c.rollback();Thread.sleep(400);}
        }
    }
}
