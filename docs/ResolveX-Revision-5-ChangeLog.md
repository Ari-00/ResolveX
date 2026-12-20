# Revision 5 change log

- Moved ticket writes from Desk into TicketService. Retained request keys, capacity rules, visibility and compatibility with the existing routes.
- Reduced repeated routing writes and deferred category locking until correlation.
- Added V5 migration for delivery intent, attempt counts, interrupted mail and category indexing.
- Changed publisher defaults to 32 IDs and 120 ms. The local mixed-workload pool now has eight slots.
- Added an administrator decision for uncertain mail. Rerunning the deferred failure fixture requires one received copy and a recorded acknowledgment.
- Added normalized title features, numeric and direction checks and a separately partitioned comparison.
- Extended keyboard and responsive browser checks. Introduced a required mailbox decision in the frontend.
- Added drain measurements, the R5 report comparison page, a learning course and interview guide.
- Kept R4 release archives and historical load data. The release does not update the remote repository.
