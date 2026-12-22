# TASK-002 API hardening: decisions

## Branch

`fix/api-hardening`

## Decisions (Erik's words)

- Give-up rule: "Yes, its better scores 0 points"
- Fix the High and low-risk Medium findings from the review now: "Fix now, just use a new branch to that"
- All-dailies +150 requires a non-give-up finish for the last daily, following the give-up scores 0 rule (Planner decision, open to change).
- Project not deployed yet, so stricter login validation and session invalidation are acceptable: "this isn't deployed yet, so doesn't bad change things"
- Web modal/accessibility fixes are a separate task (TASK-003).

## Approvals

- [x] Scope and plan (approved in chat)
- [x] Diff before commit (Code Reviewer approved; Erik: "commit")
- [x] Push / PR / merge
