// Only bounded, developer-defined labels are exported. Never put probe text in labels.
const fields = {
  4:'deadlineMisses',5:'statementMs',6:'retainedMiB',7:'allocatedKiB',
  14:'bytes',15:'rowsExamined',16:'acquisitionOrWorkTimeouts',18:'roundTrips',
  19:'planAndExecutionUs',21:'shippingQuoteMs',22:'attempts',24:'originCalls',
  25:'evictions',29:'outstanding',30:'busiest',32:'actualBalance',33:'finalVersion',
  37:'availableKiB',38:'freeFileSlots',39:'modeledThrottleMs',40:'nativeMiB',
  41:'pending',42:'initSeconds',43:'rejectedPerSecond',46:'validForSeconds',
  48:'limitKiB',50:'actual',51:'confirmed',54:'charged',57:'estimatedPollGapMs',
  58:'earliest',59:'unresolved',60:'available',62:'overlapMin',63:'included',
  64:'acceptedFiles',65:'retainedErrorTraces',66:'rejected',68:'blockedMs',
  69:'lossWindowMin',70:'totalMin',71:'rejected',72:'shortBurn'
};
const flags = {
  45:['Retired target','target=old'],49:['Stale read','visible=false'],
  52:['Missing event','missing=true'],53:['Repeated page item','3, 3'],
  56:['Missing receipt','receipt=false'],61:['Skipped settlement','run=skipped'],
  67:['Masked decline','committed=false businessAlert=false']
};
module.exports = function signal(id,row) {
  if (fields[id]) {
    const key=fields[id];
    const match=row[8].match(new RegExp('\\b'+key+'=(-?[0-9.]+)'));
    if (match) return [key,Number(match[1])];
  }
  if (flags[id]) {
    const [label,pattern]=flags[id];
    return [label,Number(row[8].includes(pattern))];
  }
  if ([1,2,8,10,17,20,27,35].includes(id)) return ['Probe duration (ms)',Number(row[4])];
  return ['Probe status',Number(row[3])];
};
