#!/usr/bin/env bash
# Check event types independently of the Kafka UI demo records and check committed application offsets.
set -euo pipefail
cd "$(dirname "$0")"
curl -fsSG http://127.0.0.1:9090/api/v1/query --data-urlencode 'query=sum by (topic,event) (weekly_business_events_total)' |
python3 -c '
import json,sys
from pathlib import Path
expected=Path("topics.txt").read_text().splitlines()
types=["BookSearched","OrderCreated","MoneyTransferred","ParcelTracked","PaymentCompleted","TransferPosted","OrderConfirmed","PointsEarned"]
required=set(zip(expected,types)) | {(expected[-1],"PointsRedeemed")}
for row in json.load(sys.stdin)["data"]["result"]:
    key=row["metric"]["topic"],row["metric"]["event"]
    if float(row["value"][1])>0:
        print(*key,row["value"][1])
        required.discard(key)
if required: sys.exit("No matching application events yet: "+str(sorted(required)))
'
docker compose exec -T -e KAFKA_OPTS= kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server kafka:29092 --describe --all-groups |
awk 'NR==FNR {expected[sprintf("senior-week%02d", NR)]=$1; next}
  $1 in expected && $2==expected[$1] {
    print $1, $2, "offset=" $4, "end=" $5, "lag=" $6
    if ($4 !~ /^[0-9]+$/ || $4==0 || $6!="0") bad=1
    seen[$1]=1
  }
  END {for (g in expected) if (!(g in seen)) {print "Missing group",g; bad=1}
       exit bad}' topics.txt -
