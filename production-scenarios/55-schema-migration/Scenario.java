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
        boolean old=n%2==0;String field=old?null:"INR";if(!bad&&field==null)field="INR";
        return field==null?error(500,"writer=v1 mandatory currency missing"):ok("writer="+(old?"v1":"v2")+" stored="+field);
    }
}
