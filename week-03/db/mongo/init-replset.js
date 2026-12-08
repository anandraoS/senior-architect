// init-replset.js - run by db/mongo/init-replset.sh through mongosh INSIDE the mongo container. GENERATED / NOT EXECUTED (UNVERIFIED, C-13).
//
// 0. Authenticate as the root user pb_mongo_admin with the password from this container's environment (process.env, so the password
//    is on no command line). A failed login quits with status 1 (expected until the first-start user creation has finished).
// 1. Ask the server for its replica-set status. On an un-initiated node replSetGetStatus FAILS with error code 94 (NotYetInitialized);
//    mongosh surfaces that failure as a thrown MongoServerError, so the catch block below turns it into a status object carrying the
//    error code and codeName. Code 94 / NotYetInitialized means "initiate now": run rs.initiate once with this single member. Any
//    other error means "not usable yet" and exits non-zero (the health check retries).
// 2. Report PRIMARY (exit 0) when this node is the writable primary, otherwise exit 1 so the health check retries.
//
// The member host is the container's own loopback address; applications connect with directConnection=true to 127.0.0.1:20303
// (the published host port), so the host name stored in the replica-set configuration is never used for discovery.
// No secret is printed here.

var adminDb = db.getSiblingDB("admin");
var rootPassword = process.env.MONGO_INITDB_ROOT_PASSWORD;
if (!rootPassword) {
  print("MONGO_INITDB_ROOT_PASSWORD is not set in the container environment");
  quit(2);
}
try {
  adminDb.auth("pb_mongo_admin", rootPassword);
} catch (e) {
  // the message of a failed login never contains the password
  print("login as pb_mongo_admin failed (expected until the root user exists): " + e.message);
  quit(1);
}

var status;
try {
  status = adminDb.runCommand({ replSetGetStatus: 1 });
} catch (e) {
  // not initiated: the driver throws a MongoServerError with code 94 / codeName NotYetInitialized; keep the details
  status = { ok: 0, code: e.code, codeName: e.codeName, errmsg: String(e.message) };
}

if (status.ok !== 1) {
  var notInitiated = status.code === 94 || status.codeName === "NotYetInitialized" ||
    /no replset config has been received/i.test(String(status.errmsg || ""));
  if (notInitiated) {
    print("replica set not initiated: running rs.initiate for rs0");
    var result;
    try {
      result = rs.initiate({ _id: "rs0", members: [{ _id: 0, host: "127.0.0.1:27017" }] });
    } catch (e) {
      print("rs.initiate threw (code " + e.code + "): " + e.message);
      quit(1);
    }
    if (result.ok !== 1) {
      print("rs.initiate failed: " + tojson(result));
      quit(1);
    }
  } else {
    print("replSetGetStatus not usable yet: " + tojson(status));
    quit(1);
  }
}

var hello = adminDb.runCommand({ hello: 1 });
if (hello.ok === 1 && hello.isWritablePrimary === true) {
  print("PRIMARY");
  quit(0);
}
print("not primary yet (isWritablePrimary=" + hello.isWritablePrimary + ")");
quit(1);
