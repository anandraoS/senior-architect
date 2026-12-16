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
        int idle=n%3==0?65:5,clientLimit=bad?90:45;
        boolean reuse=idle<clientLimit;
        String e="idleSeconds="+idle+" peerLimit=60 reuse="+reuse;
        return reuse&&idle>60?error(502,e):ok(e);
    }
}
