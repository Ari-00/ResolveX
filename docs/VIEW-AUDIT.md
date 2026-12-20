# R5 interaction inventory

The rows describe user tasks and shared views. A browser check covers the named interaction only. API checks do not prove complete keyboard usability. All JSON references point to benchmarks/raw-results.

| Screen or task | Main interaction | Evidence or gap |
|---|---|---|
| Sign in | Login, error, session renewal | security.json, a11y.json |
| Forgot password | Request recovery | recovery.json API |
| Reset | Submit code once | recovery.json API |
| Overview | Cards and deadline list | browser.json at six widths |
| My tickets | Review personal requests | live.json, browser.json |
| New ticket | Create with stable key | browser.json, ui.json |
| Ticket details | Comment, attachments, status | browser.json, security.json |
| Feedback | Rate resolved ticket | production.json API |
| Assigned tickets | Accept and resolve | browser.json keyboard and pointer |
| Available offers | Claim and refresh conflict | r4.json, ui.json |
| Engineer collaboration | Private notes and reassignment | revision.json, security.json |
| Incident list | Select a related group | admin.json |
| Incident detail | Confirm, reject or resolve | admin.json, compose.json, r4.json |
| Articles | Search, publish and open detail | admin.json for publish, search keyboard review pending |
| Analytics | Date range and downloads | r4.json, live.json |
| Team | Search and populate user | admin.json, compose.json |
| Assignment settings | Adjust weights | revision.json, a11y.json |
| Departments | Add and list | Source review in Desk.manage, browser retest pending |
| Categories | Add and list | extras.json for cache, keyboard retest pending |
| SLA policies | Adjust minutes | DatabaseTest, direct UI save retest pending |
| Notifications | Read and reconcile | ui.json, production.json |
| Audit trail | Review restricted actions | production.json, live.json |
| Preferences | Theme and alerts | revision.json, a11y.json |

## Remaining manual checks

Use only the keyboard to tab through each form, dismiss dialogs with Escape, return focus to the initiating control and retry invalid inputs. Test assistive technology with a human reviewer. Check dark mode at the same viewport widths as the overview. No formal accessibility certification is claimed.
