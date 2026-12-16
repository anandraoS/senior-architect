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
        int rate=bad?2:6,transfer=180/rate,total=transfer+15;
        return ok("GiB=180 GiBperMin="+rate+" validationAndRoutingMin=15 totalMin="+total+" RTOmin=60 breach="+(total>60));
    }
}
