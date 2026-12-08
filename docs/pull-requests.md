# Git and Pull Request Guidelines

Back to [README](../README.md)

## 1. One branch per Jira ticket

Always start from an up-to-date `main`:

```bash
git checkout main
git pull origin main
git checkout -b feat/MCBH-14_english_french_localization
```

Branch name: `type/MCBH-<id>_short_description`

| Type | Use it for |
| --- | --- |
| `feat/` | A user story or new feature |
| `bug/` | Fixing a bug |
| `doc/` | Documentation only |
| `conf/` | Setup, CI, Docker, config |

Never commit or push directly to `main`. It is protected and will refuse the push.

## 2. Commits

Commit often, with messages that say what changed:

```
feat(MCBH-14): add language switcher to header
fix(MCBH-22): stop double booking at 5 pm
test(MCBH-14): add LanguageService tests
```

Before committing, run `git status` and check you're not adding `node_modules/`, `dist/`, `build/` or `.env`.

## 3. Keep your branch up to date

At least once a day, and always before opening a PR:

```bash
git fetch origin
git merge origin/main
```

Merge conflicts are normal when two people touch the same file. Open the file, keep the right lines, delete the `<<<<<<<`, `=======` and `>>>>>>>` markers, then `git add` the file and `git commit`. If you're unsure, ask the person who wrote the other side.

## 4. Pull requests

**Title:** `feat(MCBH-<id>): short description`. Lowercase, no period at the end.
Examples: `feat(MCBH-14): add english/french localization`, `bug(MCBH-31): fix price rounding on invoices`.

**Description:** the template fills in automatically. Complete every section. Write "N/A" when a section doesn't apply, and don't delete it.

**Size:** keep PRs small, ideally under 400 changed lines. Two small PRs get reviewed faster than one huge one.

**Draft PRs:** open the PR as a **Draft** early if you want feedback before you're done. Click "Ready for review" when it's finished.

## 5. Reviews

- Every PR needs **1 approval** and a **green CI** before it can be merged.
- Reviewers are requested automatically from `.github/CODEOWNERS`. Add a teammate who knows the area too.
- Reviewers should answer within **24 hours**. If a PR waits longer, mention it in the team channel.
- If you push new commits after an approval, the approval is reset and the reviewer needs to approve again.
- Every review comment must be resolved (fixed, or answered) before merging.

**Reviewer checklist:**

- [ ] I pulled the branch and ran it, or I checked the screenshots for UI changes
- [ ] The code is in the right place (`core/`, `shared/`, `features/<feature>/`, or the right service and layer)
- [ ] There are tests for the new logic, and CI passes
- [ ] No hard-coded UI text: everything is in `en.json` and `fr.json`
- [ ] No hard-coded URLs, keys or passwords
- [ ] Backend: validation on request DTOs, errors go through `GlobalControllerExceptionHandler`
- [ ] Database: a new Flyway migration, not an edit to an old one
- [ ] New service-to-service call: the C4 L2 diagram is updated

## 6. Merging

- Use **Squash and merge**. The PR title becomes the commit on `main`, with the PR number added at the end, like `feat(MCBH-14): add english/french localization (#12)`. Don't remove the number.
- The author merges their own PR once it's approved and green.
- The branch is deleted automatically after the merge. Start your next ticket from a fresh `main` (step 1).
