# Proposal: a data-driven improvement pipeline for the Tokalot Keyboard

Status: proposal, for discussion. This PR changes no code. It is a feature request and a pipeline plan.

## Why

The keyboard's autocorrect and suggestions (`Autocorrect.kt`, `KeyboardWords.kt`, `TypingHistory.kt`,
`LearnLog.kt`, `TapCalibration.kt`, `SpokenWords.kt`) are a hand-tuned scoring formula, not a trained model:
word frequency from a bundled list, minus an edit-distance cost that knows about key positions, plus bigram and
trigram context, plus the user's own history. The constants (`SURE_ENOUGH = 6`, `CLOSE_ENOUGH = 1.0`, the 3.5 per
edit, the learn thresholds in `KeyboardLearn`) were picked by hand and checked against ~40 unit tests.

That is a reasonable start, but it means three things are missing:

1. **No measurement.** Nothing records how often a correction was right. The app keeps counters (undos, fixes,
   tap averages) but throws away the actual events, so "autocorrect feels worse than Gboard" can't be turned into
   something a person or a coding agent can act on.
2. **No tuning loop.** Changing a constant means guessing, shipping, and waiting for someone to say whether it felt better.
3. **No path to a learned model.** A small neural model needs data from real typing on real keys, and none is collected.

## Goals and non-goals

Goals: make the hand-tuned algorithm improvable with evidence; let a coding agent (Claude) read a person's
real typing trouble as data, not as "this wasn't working for me"; collect the data that a later learned model
would need.

Non-goals: sending anything automatically, running analytics, crash reporting, or putting typed text in a public
GitHub issue. Nothing leaves the phone unless the user exports it themselves. This must fit the existing Privacy page.

## Proposed pipeline

### 1. Typing diary (on device, opt-in, off by default)

A new Privacy switch, "Keyboard: keep a typing diary for tuning". One event per finished word:

| Field | Example |
|---|---|
| typed word (as keys were tapped) | `wrold` |
| what autocorrect did | corrected to `world` / left alone / suggested `world`, `would` |
| the score breakdown | frequency, edit cost, context, personal, spoken |
| what the user did next | accepted / undid / retyped as `X` / picked suggestion #n / ignored |
| context | previous word(s) as tokens, field type (text, email, password, URL), time |
| taps | per-letter touch offset (the data `TapCalibration` already reads) |

Rules: never recorded in password, email, URL, number or "private" fields; capped size and age; stored in the
app's private files like `LearnLog`; excluded from backup and sync; a one-tap "Delete diary". Words can be
stored hashed or masked for a "shape only" mode (length, keys, outcome), for people who want to share less.

### 2. Export a digest, not a raw dump

An "Export for tuning" button builds a **digest** on the phone and shares it as a file the user chooses where to send,
for example into a private Claude conversation. The digest is what a model can use as context:

- summary counts: corrections made, undone, retyped, per-month trend;
- the top confusions: `typed -> intended` pairs ranked by cost to the user, with counts;
- the worst false corrections (right word changed to wrong) and misses (typo left alone);
- per-letter tap offset table and the keys with the most near-misses;
- the current constants and keyboard version, so a suggestion refers to the real build;
- optionally a sample of raw events, only if the user ticks a box, with a preview before export.

The user can read the file before sending it. Nothing here goes to a public issue.

### 3. A replay harness in the repo

A small tool and unit-test style harness that feeds an exported diary through `Autocorrect` and reports, for a given set
of constants: corrections that would now be made or dropped, how many of the user's undos they would have avoided, and
how many real fixes they would lose. This turns a tuning idea ("raise `SURE_ENOUGH` to 7") into a number before it ships.
It runs in CI on a small synthetic fixture so it can't rot, and locally on a real diary.

### 4. Agent-readable context

Add `docs/keyboard/TUNING.md` (what each constant does, what moved it before, how to run the replay) and a short
`CLAUDE.md` section so a coding agent starts a tuning session knowing the formula, the knobs, the harness and the rules.
The prompt a user pastes next to their digest: "here is my digest and what I've noticed; what would you change?".

### 5. Ship through the beta channel

A tuning change goes out as a `[beta]` build, which the existing workflow already publishes. After a few days the user
exports a new digest and the harness compares the undo and retype rates before and after. Promote to a release only if
they improve.

### 6. Later: a learned model

Once diaries from several people exist (with each person's consent), there is a training set of real mobile typing:
taps, intended words, outcomes. Candidates, from cheapest to most work:

1. keep the formula and **learn its weights** (logistic regression on the score features), which is small and explainable;
2. a small learned **error model** for taps (touch position to letter probabilities) feeding the existing formula;
3. a small on-device **language model** for next-word and context scoring, replacing the bigram/trigram tables.

Each step is evaluated by the same replay harness, so a learned model has to beat the hand-tuned one on held-out data
before it replaces it. The formula stays as the fallback.

## Public data, and its limits

Public data helps with the language side but not with how this keyboard's users tap:

- GitHub Typo Corpus: a large multilingual set of misspellings and grammar fixes mined from commits
  (<https://arxiv.org/abs/1911.12893>). Good for what people misspell, but it is edited code and docs, not thumb typing.
- Context-aware typo-correction work that augments training data (<https://arxiv.org/abs/2005.01158>) shows synthetic
  typos can stand in where real ones are scarce.
- Large academic mobile-typing datasets and spelling-error corpora also exist (for example from HCI research groups).
  These need to be checked for licence and fitness before use. I have not verified them for this proposal.
- Public text for language modelling (the bundled word list was built from such sources, see `tools/keyboard/`).

None of it has this keyboard's key layout, touch noise or the user's own vocabulary, so real diaries are still what
makes a model good for these users. Public data is best used to pre-train, and diaries to fit.

## Suggested order of work

1. This doc agreed, and the privacy rules signed off.
2. Typing diary and digest export (Android only), behind the new switch.
3. Replay harness and `TUNING.md`.
4. First tuning round with the author's own diary, shipped as a beta.
5. Decide on a learned model once there is enough data.

## Open questions

- Who else would contribute diaries, and how is consent recorded?
- Where does an exported digest go (a private chat, a private repo, a form)? It should never be a public issue.
- Should the desktop apps get the same diary, or is this Android-only?
- How big does the dataset need to be before step 6 is worth starting?
