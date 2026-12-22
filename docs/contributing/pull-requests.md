# Git and Pull Request Guidelines

Back to [README](../../README.md) · [Documentation guide](../documentation.md)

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

- [ ] The change follows the [feature principles](feature-principles.md) that apply to it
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

## 7. Code quality checks

Every PR to `main` runs these checks. They must be green before you can merge.

| Check | What fails it | Fix it locally |
| --- | --- | --- |
| **Qodana (backend)** | A new unused import or value, possible null pointer, always-true/false condition or redundant code in the Java you changed | IntelliJ: **Code > Code Cleanup**, or **Alt+Enter** on the highlighted code |
| **Frontend lint (ESLint + Prettier)** | An ESLint **error** (warnings don't fail), or a file you changed that isn't formatted | Fix only the files you changed (see below), or use **Quality fix** |
| **Frontend (build + tests)** | A failing test, or coverage below the thresholds in `angular.json` (80% lines) | `cd frontend`, then `npm run test:ci` |
| **Backend (Gradle tests + JaCoCo)** | A Java file you changed with trailing spaces, tab indents or no final newline; a failing test; or a service covering less than 80% of its lines | `cd backend`, then `.\gradlew spotlessApply` for formatting, and `.\gradlew test jacocoTestReport jacocoTestCoverageVerification` for tests and coverage |

Before you push frontend changes, fix and check only the files you changed. Don't run `npm run lint:fix` or `npm run format` on their own: they rewrite every file in `src`, not just yours, and fill your PR with unrelated changes.

```bash
cd frontend
npx eslint --fix src/app/features/booking/booking-page/booking-page.ts
npx prettier --write src/app/features/booking/booking-page/booking-page.ts src/app/features/booking/booking-page/booking-page.html
npm run test:ci
```

Replace the example paths with your own files. `git status` lists the files you changed; drop the `frontend/` at the start of each path, since the commands run from `frontend`.

**In IntelliJ:** turn on **Settings > Languages & Frameworks > JavaScript > Code Quality Tools > ESLint > Run eslint --fix on save** and **Settings > Languages & Frameworks > JavaScript > Prettier > Run on save**. Your files are then fixed every time you save, and you don't need the commands above.

**Quick fix in CI:** Actions > **Quality fix** > Run workflow > pick **your branch** > mode **fix-branch**. It fixes what can be fixed automatically in the files your branch changed and commits the fixes to your branch. Then run `git pull`. Anything left needs a manual fix.

**Problems that were already in `main`** don't count against your PR (Qodana compares with `backend/.qodana/baseline.sarif.json`).

**False alarm?** Don't disable the rule for everyone. Add a one-line exception with a reason, and mention it in the PR:

- Java: `@SuppressWarnings("unused") // called by Spring`
- TypeScript: `// eslint-disable-next-line @typescript-eslint/no-unnecessary-condition -- tests pass partial routes`

**Known false alarms handled in `backend/qodana.yaml`** (the `exclude` list, one path per file). Add your file there in the same PR:

- A new custom constraint annotation (like `ValidPhoneNumber.java`) goes under `unused`: its `message()`, `groups()` and `payload()` are called by the validator through reflection, so Qodana thinks they're never used.
- A new service's `messages_fr.properties` goes under `SpellCheckingInspection`: the spell check reads French as typos.

The rules are in `backend/.qodana/mcbh-profile.yaml` and `frontend/eslint.config.js`.