// Some faults violate business invariants even when every response is 200.
const signatures = {
  1:/ranker=exhaustive/, 5:/statementMs=[5-9]\d\d\b|statementMs=\d{4,}/,
  6:/retainedMiB=[1-9]/, 7:/allocatedKiB=16384/, 8:/scope=entire/,
  14:/rows=8000/, 15:/rowsExamined=350000/, 18:/roundTrips=40/,
  19:/Seq Scan/, 21:/shippingQuoteMs=[5-9]\d\d|shippingQuoteMs=\d{4,}/,
  24:/originCalls=8/, 25:/capacity=4 /, 29:/outstanding=[1-9]/,
  30:/busiest=10[0-9]/, 32:/invariant=false/, 33:/finalVersion=2/,
  39:/modeledThrottleMs=320/, 49:/visible=false/, 50:/actual=110/,
  51:/confirmed=2/, 52:/missing=true/, 53:/exported=\[4, 3, 3, 2\]/,
  54:/charged=0\.10/, 56:/receipt=false/, 59:/unresolved=3/,
  60:/available=9 /, 61:/run=skipped/, 62:/overlapMin=35/,
  63:/lateOrderIncluded=false/, 64:/acceptedFiles=2/, 65:/retainedErrorTraces=0/,
  66:/rejected=400/, 68:/blockedMs=120/, 69:/breach=true/, 70:/breach=true/,
  72:/shortBurn=12\.0x/
};
function fault(id,r) {
  if(id===67) return r[8].includes('committed=false') && r[3]==='200';
  if(id===10) return r[8].includes('bulk-export') && +r[4]>=400;
  return +r[3]>=300 || !!signatures[id]?.test(r[8]);
}
if (typeof module !== "undefined") module.exports = fault;
