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
        int end=95,next=bad?60:Math.max(end,60);
        return ok("firstEndMin="+end+" secondStartMin="+next+" overlapMin="+Math.max(0,end-next));
    }
}
