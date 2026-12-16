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
        var files=new HashSet<Integer>();
        for(int i=0;i<(bad?1024:32);i++)files.add(i);
        String e="freeMiB=8192 freeFileSlots="+(1024-files.size());
        return files.size()>=1024?error(507,e):ok(e);
    }
}
