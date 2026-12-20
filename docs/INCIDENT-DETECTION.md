# INCIDENT DETECTION

Rules.words splits lowercase titles, drops short terms and common words, and deduplicates tokens. Similarity is intersection size divided by the geometric mean of both set sizes. This binary cosine heuristic uses no trained model. Automation.correlate checks unresolved same-category reports within rx.window minutes (10). At rx.threshold (0.8) or above, rx.reporters (5) unique accounts trigger a suspected incident. A matching active parent is reused. Admins can reject, confirm, send an update or resolve with a root cause.

RulesTest.evaluate labels the first five VPN variants positive and the remaining five negative. This is a small sanity check, not an independent validation corpus. Synonyms and near-identical unrelated titles remain hard cases. The threshold has not been tuned on production data.

## Template study
Run benchmarks/scripts/study.ps1 after compiling the Java classes. The experiment uses the production similarity implementation. The first six service names tune the threshold over 60 labeled pairs. Six additional names supply 60 held-out pairs with the same templates. The highest tuning F1 was at 0.80. The held-out examples produced 30 true positives, 6 false positives, 6 false negatives and 18 true negatives. Precision, recall and F1 were each 83.33%. The study does not estimate generalization to new wording. Raw titles and decisions are in benchmarks/raw-results/titles.csv and correlation.csv.


## Revision 4

The fixed 0.80 cosine rule also runs on 24 hand-written pairs in tests/fixtures/heldout.csv. These pairs are separate from the earlier template study and were not used to tune the threshold. See benchmarks/scripts/HeldOut.java and heldout.csv under raw-results. Batch timing includes five submissions and observation via API. Equal database timestamps within one transaction cannot measure message delivery.

In 24 held-out synthetic pairs, six true positives, three false positives, six false negatives and nine true negatives gave 66.7% precision, 50.0% recall and 57.1% F1. Similar titles alone are unreliable for determining root cause. An administrator reviews suggested incidents. The five simultaneous submissions and first observed link took 167.844 ms in one run. This is one elapsed observation and cannot support percentile claims.

## Revision 5 comparison

The current rule normalizes selected service terms and symptoms, then rejects inconsistent directions, intended requests, negations and separate numeric error tokens. The threshold remains 0.80. The 24 old examples informed development. Their F1 increased from 57.1% to 66.7% by removing three false matches. Missed positives remained at six.

On the separate 40-pair test partition, baseline F1 was 27.6% and R5 F1 was 70.6%. R5 had 12 true matches, one false match, nine missed positives and 18 true negatives. Ten additional validation pairs were kept separate. These synthetic pairs use a limited vocabulary and were authored with knowledge of the rule. They are unsuitable for production accuracy claims. Mixed alphanumeric codes, unseen wording and complex negation require more testing.

From the project root after Maven verification, compile benchmarks/scripts/Fifth.java against backend/target/classes into backend/target/test-classes. Run rx.Fifth with both directories on the Java classpath. Inspect evaluation5.csv under benchmarks/raw-results.
