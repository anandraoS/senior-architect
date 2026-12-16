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
        try(var server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));
            var client=new Socket()){
            client.connect(server.getLocalSocketAddress(),1000);
            server.setSoTimeout(1000);client.setSoTimeout(1000);
            try(var peer=server.accept()){
                if(bad)peer.setSoLinger(true,0);
                else peer.getOutputStream().write(42);
            }
            try{return client.getInputStream().read()==42?ok("byte received"):error(502,"EOF before response");}
            catch(SocketException ex){return error(502,"peer reset "+ex.getClass().getSimpleName());}
        }
    }
}
